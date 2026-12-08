<?php
declare(strict_types=1);

// Copy this file to config.php on the server or provide the same values as
// environment variables. Never commit production credentials.
return [
    'db_host' => getenv('TODO_DB_HOST') ?: '127.0.0.1',
    'db_name' => getenv('TODO_DB_NAME') ?: 'todolist',
    'db_user' => getenv('TODO_DB_USER') ?: 'todolist_api',
    'db_password' => getenv('TODO_DB_PASSWORD') ?: '',
    'token_ttl_days' => max(1, (int)(getenv('TODO_TOKEN_TTL_DAYS') ?: 90)),
    'max_sync_items' => max(1, min(500, (int)(getenv('TODO_MAX_SYNC_ITEMS') ?: 200))),
];
