<?php
declare(strict_types=1);

final class TodoListApi
{
    private PDO $db;
    private array $config;

    public function __construct()
    {
        $configPath = dirname(__DIR__) . '/config.php';
        if (!is_file($configPath)) {
            throw new RuntimeException('Missing backend/php/config.php');
        }
        $this->config = require $configPath;
        $dsn = sprintf(
            'mysql:host=%s;dbname=%s;charset=utf8mb4',
            $this->config['db_host'],
            $this->config['db_name']
        );
        $this->db = new PDO($dsn, $this->config['db_user'], $this->config['db_password'], [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);
    }

    public function run(): void
    {
        $method = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
        $path = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/';
        $path = rtrim($path, '/') ?: '/';

        if ($method === 'GET' && ($path === '/v1/health' || $path === '/health')) {
            $this->respond(200, ['ok' => true, 'status' => 'ok', 'api' => 'todolist-sync-v1']);
        }

        if ($method === 'DELETE' && $path === '/v1/account') {
            $userId = $this->authenticatedUserId();
            $this->deleteAccount($userId);
        }

        if ($method !== 'POST') {
            $this->respond(405, ['error' => 'method_not_allowed']);
        }

        $body = $this->readJsonBody();
        if ($path === '/v1/auth/register') {
            $this->register($body);
        } elseif ($path === '/v1/auth/login') {
            $this->login($body);
        } elseif ($path === '/v1/auth/logout') {
            $this->logoutCurrentToken();
        } elseif ($path === '/v1/account/delete') {
            $userId = $this->authenticatedUserId();
            $this->deleteAccount($userId);
        } elseif ($path === '/v1/sync') {
            $userId = $this->authenticatedUserId();
            $this->sync($userId, $body);
        } else {
            $this->respond(404, ['error' => 'not_found']);
        }
    }

    private function register(array $body): never
    {
        $name = trim((string)($body['name'] ?? ''));
        $email = strtolower(trim((string)($body['email'] ?? '')));
        $password = (string)($body['password'] ?? '');
        if ($name === '' || mb_strlen($name) > 120 || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
            $this->respond(422, ['error' => 'invalid_registration']);
        }
        if (strlen($password) < 4 || strlen($password) > 200) {
            $this->respond(422, ['error' => 'password_policy']);
        }

        try {
            $insert = $this->db->prepare('INSERT INTO users (name, email, password_hash) VALUES (?, ?, ?)');
            $insert->execute([$name, $email, password_hash($password, PASSWORD_DEFAULT)]);
        } catch (PDOException $error) {
            if ($error->getCode() === '23000') {
                $this->respond(409, ['error' => 'email_already_registered']);
            }
            throw $error;
        }
        $this->respond(201, $this->issueSession((int)$this->db->lastInsertId(), $name, $email));
    }

    private function login(array $body): never
    {
        $email = strtolower(trim((string)($body['email'] ?? '')));
        $password = (string)($body['password'] ?? '');
        $query = $this->db->prepare('SELECT id, name, email, password_hash FROM users WHERE email = ? LIMIT 1');
        $query->execute([$email]);
        $user = $query->fetch();
        if (!$user || !password_verify($password, $user['password_hash'])) {
            $this->respond(401, ['error' => 'invalid_credentials']);
        }
        if (password_needs_rehash($user['password_hash'], PASSWORD_DEFAULT)) {
            $update = $this->db->prepare('UPDATE users SET password_hash = ? WHERE id = ?');
            $update->execute([password_hash($password, PASSWORD_DEFAULT), $user['id']]);
        }
        $this->respond(200, $this->issueSession((int)$user['id'], $user['name'], $user['email']));
    }

    private function issueSession(int $userId, string $name, string $email): array
    {
        $token = bin2hex(random_bytes(32));
        $tokenHash = hash('sha256', $token);
        $expiresAt = (new DateTimeImmutable('now', new DateTimeZone('UTC')))
            ->modify('+' . $this->config['token_ttl_days'] . ' days')
            ->format('Y-m-d H:i:s');
        $insert = $this->db->prepare('INSERT INTO access_tokens (user_id, token_hash, expires_at) VALUES (?, ?, ?)');
        $insert->execute([$userId, $tokenHash, $expiresAt]);
        return [
            'ok' => true,
            'token' => $token,
            'accessToken' => $token,
            'tokenType' => 'Bearer',
            'expiresAt' => $expiresAt . ' UTC',
            'user' => ['id' => (string)$userId, 'name' => $name, 'email' => $email],
        ];
    }

    private function authenticatedUserId(): int
    {
        $header = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
        if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $header, $match)) {
            $this->respond(401, ['error' => 'missing_or_invalid_token']);
        }
        $query = $this->db->prepare(
            'SELECT user_id FROM access_tokens WHERE token_hash = ? AND expires_at > UTC_TIMESTAMP() LIMIT 1'
        );
        $query->execute([hash('sha256', strtolower($match[1]))]);
        $userId = $query->fetchColumn();
        if (!$userId) {
            $this->respond(401, ['error' => 'expired_token']);
        }
        return (int)$userId;
    }

    private function logoutCurrentToken(): never
    {
        $header = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
        if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $header, $match)) {
            $this->respond(401, ['error' => 'missing_or_invalid_token']);
        }
        $delete = $this->db->prepare('DELETE FROM access_tokens WHERE token_hash = ?');
        $delete->execute([hash('sha256', strtolower($match[1]))]);
        $this->respond(200, ['status' => 'logged_out']);
    }

    private function deleteAccount(int $userId): never
    {
        $this->db->beginTransaction();
        try {
            $revokeTokens = $this->db->prepare('DELETE FROM access_tokens WHERE user_id = ?');
            $revokeTokens->execute([$userId]);
            $deleteTasks = $this->db->prepare('DELETE FROM tasks WHERE user_id = ?');
            $deleteTasks->execute([$userId]);
            $deleteUser = $this->db->prepare('DELETE FROM users WHERE id = ?');
            $deleteUser->execute([$userId]);
            $this->db->commit();
        } catch (Throwable $error) {
            $this->db->rollBack();
            throw $error;
        }
        $this->respond(200, ['status' => 'account_deleted']);
    }

    private function sync(int $userId, array $body): never
    {
        $changes = $body['changes'] ?? [];
        $cursor = filter_var($body['cursor'] ?? 0, FILTER_VALIDATE_INT);
        if (!is_array($changes) || $cursor === false || $cursor < 0 || count($changes) > $this->config['max_sync_items']) {
            $this->respond(422, ['error' => 'invalid_sync_request']);
        }

        $this->db->beginTransaction();
        try {
            // Lock this account while applying a batch so its change cursor is strictly increasing.
            $lockUser = $this->db->prepare('SELECT id FROM users WHERE id = ? FOR UPDATE');
            $lockUser->execute([$userId]);
            if (!$lockUser->fetchColumn()) {
                $this->db->rollBack();
                $this->respond(401, ['error' => 'account_not_found']);
            }
            $maxCursorQuery = $this->db->prepare(
                'SELECT COALESCE(MAX(server_updated_at), 0) FROM tasks WHERE user_id = ?'
            );
            $maxCursorQuery->execute([$userId]);
            $nextServerCursor = max((int)floor(microtime(true) * 1000), (int)$maxCursorQuery->fetchColumn() + 1);

            $find = $this->db->prepare(
                'SELECT client_updated_at FROM tasks WHERE user_id = ? AND sync_id = ? LIMIT 1'
            );
            $upsert = $this->db->prepare(
                'INSERT INTO tasks (user_id, sync_id, payload_json, client_updated_at, server_updated_at, is_deleted)
                 VALUES (?, ?, ?, ?, ?, ?)
                 ON DUPLICATE KEY UPDATE payload_json = VALUES(payload_json),
                    client_updated_at = VALUES(client_updated_at),
                    server_updated_at = VALUES(server_updated_at),
                    is_deleted = VALUES(is_deleted)'
            );
            foreach ($changes as $change) {
                if (!is_array($change)) {
                    throw new InvalidArgumentException('Invalid task change');
                }
                $syncId = strtolower(trim((string)($change['syncId'] ?? '')));
                $updatedAt = filter_var($change['updatedAt'] ?? null, FILTER_VALIDATE_INT);
                $payload = $change['payload'] ?? null;
                if (!preg_match('/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/', $syncId)
                    || $updatedAt === false || $updatedAt < 0 || !is_array($payload)) {
                    throw new InvalidArgumentException('Invalid task change fields');
                }
                $find->execute([$userId, $syncId]);
                $knownUpdatedAt = $find->fetchColumn();
                // Deterministic last-write-wins; timestamps are generated by the client in UTC epoch millis.
                if ($knownUpdatedAt !== false && (int)$knownUpdatedAt > $updatedAt) {
                    continue;
                }
                $upsert->execute([
                    $userId,
                    $syncId,
                    json_encode($payload, JSON_THROW_ON_ERROR | JSON_UNESCAPED_UNICODE),
                    $updatedAt,
                    $nextServerCursor++,
                    !empty($change['deleted']) ? 1 : 0,
                ]);
            }
            $this->db->commit();
        } catch (Throwable $error) {
            $this->db->rollBack();
            if ($error instanceof InvalidArgumentException || $error instanceof JsonException) {
                $this->respond(422, ['error' => 'invalid_sync_change']);
            }
            throw $error;
        }

        $pull = $this->db->prepare(
            'SELECT sync_id, payload_json, client_updated_at, server_updated_at, is_deleted
             FROM tasks WHERE user_id = ? AND server_updated_at > ? ORDER BY server_updated_at ASC LIMIT 500'
        );
        $pull->execute([$userId, $cursor]);
        $tasks = [];
        $nextCursor = $cursor;
        foreach ($pull->fetchAll() as $row) {
            $nextCursor = max($nextCursor, (int)$row['server_updated_at']);
            $tasks[] = [
                'syncId' => $row['sync_id'],
                'payload' => json_decode($row['payload_json'], true, 512, JSON_THROW_ON_ERROR),
                'updatedAt' => (int)$row['client_updated_at'],
                'serverUpdatedAt' => (int)$row['server_updated_at'],
                'deleted' => (bool)$row['is_deleted'],
            ];
        }
        $this->respond(200, ['cursor' => $nextCursor, 'tasks' => $tasks]);
    }

    private function readJsonBody(): array
    {
        $raw = file_get_contents('php://input');
        if ($raw === false || strlen($raw) > 2_000_000) {
            $this->respond(413, ['error' => 'request_too_large']);
        }
        try {
            $body = json_decode($raw, true, 512, JSON_THROW_ON_ERROR);
        } catch (JsonException) {
            $this->respond(400, ['error' => 'invalid_json']);
        }
        if (!is_array($body)) {
            $this->respond(400, ['error' => 'invalid_json_object']);
        }
        return $body;
    }

    private function respond(int $status, array $body): never
    {
        http_response_code($status);
        echo json_encode($body, JSON_UNESCAPED_UNICODE | JSON_INVALID_UTF8_SUBSTITUTE);
        exit;
    }
}
