# Backend de sincronización ToDoList (PHP + MySQL)

Este servicio permite que varios dispositivos intercambien tareas de una misma cuenta. La app conserva sus datos localmente y sincroniza cambios mediante HTTPS.

## Requisitos

- PHP 8.1 o posterior con extensiones PDO, `pdo_mysql` y `mbstring`.
- MySQL 8 o compatible.
- Un dominio o subdominio con certificado TLS válido. No publiques este API por HTTP sin cifrar.

## Instalación

1. Crea una base de datos MySQL y un usuario exclusivo para la app, con permisos sobre esa base de datos solamente.
2. Importa `schema.sql`.
3. Copia `config.example.php` como `config.php` en la carpeta `backend/php/` del servidor y configura `TODO_DB_HOST`, `TODO_DB_NAME`, `TODO_DB_USER` y `TODO_DB_PASSWORD` en el entorno del servidor. Mantén `config.php` fuera del control de versiones.
4. Publica el contenido de `public/` como raíz web y configura el servidor para enviar las rutas `/v1/*` a `public/index.php`. No expongas `src/`, `config.php` ni `schema.sql` desde el servidor web.
5. Confirma que `https://TU-DOMINIO/v1/health` responde `{"status":"ok","api":"todolist-sync-v1"}`.

## Rutas

- `GET /v1/health`: comprobación de disponibilidad.
- `POST /v1/auth/register`: recibe `{ "name", "email", "password" }` y crea una cuenta.
- `POST /v1/auth/login`: recibe `{ "email", "password" }` y devuelve un token Bearer.
- `POST /v1/sync`: requiere `Authorization: Bearer <token>` y recibe `{ "cursor": 0, "changes": [...] }`.

Cada cambio de tarea tiene esta forma:

```json
{
  "syncId": "c0a80101-0000-4000-8000-000000000001",
  "updatedAt": 1795300000000,
  "deleted": false,
  "payload": { "title": "Ejemplo", "category": "Personal" }
}
```

La respuesta de sincronización contiene el cursor nuevo y las tareas cambiadas desde el cursor anterior. El campo `deleted` es una marca de borrado sincronizable; debe conservarse como tombstone para que una tarea eliminada no reaparezca en otro dispositivo. El conflicto se resuelve con la última fecha de edición del cliente.

## Prueba rápida

```sh
curl https://TU-DOMINIO/v1/health
curl -X POST https://TU-DOMINIO/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Usuario","email":"usuario@example.com","password":"CAMBIAR-ESTA-CLAVE"}'
```

La app Android aún necesita la URL publicada para completar el enlace y validar la sincronización real entre dispositivos.
