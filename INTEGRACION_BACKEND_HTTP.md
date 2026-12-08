# Diseño de integración HTTP y backend para ToDoList

## 1. Estado actual

El repositorio incluye un backend inicial en `backend/php/` con API PHP/MySQL. Define estas rutas:

- `GET /v1/health`: comprueba que el servicio esté disponible.
- `POST /v1/auth/register`: registra una cuenta y devuelve un token Bearer.
- `POST /v1/auth/login`: verifica las credenciales y devuelve un token Bearer.
- `POST /v1/sync`: recibe cambios de tareas y devuelve cambios desde un cursor.

El backend no está desplegado y la app Android todavía no lo consume. Por eso, hoy los datos se guardan localmente en SQLite y no se sincronizan entre teléfonos. No debe mostrarse la sincronización como activa hasta completar despliegue, conexión y pruebas de extremo a extremo.

## 2. Arquitectura objetivo

```text
Interfaz Android
      │ acciones
      ▼
Repositorio de tareas ───── SQLite local (fuente de uso offline)
      │ cola de cambios
      ▼
SyncWorker / servicio en segundo plano
      │ HTTPS + JSON + Bearer token
      ▼
API PHP ─────────────── MySQL
```

La interfaz seguirá leyendo y escribiendo en SQLite. La red nunca debe ser necesaria para crear, editar, completar o consultar tareas. Un trabajador de sincronización enviará los cambios pendientes cuando haya conectividad y descargará cambios remotos después.

## 3. Configuración del entorno

### Desarrollo y producción

1. Desplegar `backend/php/public/` como raíz web.
2. Usar PHP 8.1 o posterior con `pdo_mysql` y `mbstring`.
3. Crear MySQL y cargar `backend/php/schema.sql`.
4. Guardar host, base, usuario y contraseña en variables de entorno del servidor. No subir `config.php` con secretos al repositorio.
5. Configurar el servidor para enviar `/v1/*` a `public/index.php`; impedir el acceso web a `src/`, `config.php` y `schema.sql`.
6. Instalar un certificado TLS válido y redirigir HTTP a HTTPS.
7. Confirmar `GET https://<dominio>/v1/health` antes de apuntar Android al servicio.
8. Mantener URL y credenciales de prueba separadas de producción.

La app Android debe recibir la URL desde configuración de compilación (`BuildConfig` o una propiedad Gradle protegida). No debe llevar una URL de pruebas incrustada en el código. En producción, permitir solo HTTPS y mantener desactivado el tráfico en claro.

## 4. Contrato HTTP

### Registro e inicio de sesión

`POST /v1/auth/register`

```json
{"name":"Nombre","email":"persona@example.com","password":"una-clave-larga"}
```

`POST /v1/auth/login`

```json
{"email":"persona@example.com","password":"una-clave-larga"}
```

La respuesta de autenticación contiene un token de acceso, su vencimiento y el perfil remoto. Android debe conservar el token en almacenamiento protegido por Android Keystore, no en texto legible dentro de SQLite o DataStore. La contraseña se envía únicamente por HTTPS durante autenticación; no se guarda en el teléfono para sincronizar tareas.

### Sincronización

`POST /v1/sync`

Cabeceras:

```http
Authorization: Bearer <token>
Content-Type: application/json
```

Cuerpo actual esperado por el backend:

```json
{
  "cursor": 0,
  "changes": [
    {
      "syncId": "c0a80101-0000-4000-8000-000000000001",
      "updatedAt": 1795300000000,
      "deleted": false,
      "payload": {"title":"Ejemplo","category":"Personal"}
    }
  ]
}
```

La respuesta contiene un cursor nuevo y la lista de cambios remotos. Hay que tratar `syncId` como identidad estable de una tarea, distinta del ID autoincremental local. El cursor se guarda por cuenta remota y se avanza solo después de aplicar con éxito todos los cambios recibidos.

## 5. Cambios necesarios en Android

### Modelo y base local

Agregar mediante migración SQLite, sin borrar tareas existentes:

- `sync_id`: UUID estable.
- `updated_at`: fecha UTC en milisegundos.
- `sync_state`: pendiente, sincronizado o error.
- `deleted_at`/marca tombstone para conservar eliminaciones hasta que el servidor las confirme.

La migración debe ser idempotente y asignar UUID a todas las tareas actuales. El ID local y `user_id` siguen siendo internos del dispositivo; la cuenta remota debe tener una asociación explícita con el perfil local.

### Cliente de red

Crear una capa separada, por ejemplo:

- `data/remote/SyncApiClient.kt`: llamadas HTTP y parseo de respuestas.
- `data/remote/AuthApiClient.kt`: registro, login, renovación/reautenticación y salida.
- `data/TaskSyncRepository.kt`: coordinación de SQLite, cursor y cola.
- `worker/TaskSyncWorker.kt`: ejecución con conectividad y reintentos.

Todas las llamadas deben ejecutarse fuera del hilo principal, con timeout de conexión/lectura, tamaño máximo de respuesta, errores tipados y cierre correcto de streams. No registrar contraseñas, tokens ni contenido de tareas en logs.

### Algoritmo de sincronización

1. Leer el perfil remoto y el cursor guardados.
2. Tomar un lote acotado de cambios locales pendientes.
3. Enviar tombstones junto con cambios normales; no eliminar un tombstone hasta que el servidor lo confirme.
4. Recibir cambios remotos desde el cursor anterior.
5. Aplicar el lote en una transacción SQLite por `sync_id`.
6. Actualizar cursor y estados locales únicamente cuando la transacción termine correctamente.
7. Si hay error de red, dejar los cambios pendientes y reintentar con espera incremental.
8. Si el token venció, detener el ciclo y pedir autenticación de nuevo sin descartar datos locales.

El backend actual usa última modificación gana para conflictos. Antes de habilitarlo en producción, se debe comprobar que los relojes desfasados no provoquen pérdida silenciosa. Para casos de empate o diferencias pequeñas conviene definir una regla determinista y mostrar cuándo una edición remota reemplazó otra local.

## 6. Seguridad y privacidad

- Solo HTTPS con certificado válido; nunca enviar tokens por URL.
- Tokens aleatorios de alta entropía, almacenados con hash en servidor y protegidos con Android Keystore en el cliente.
- Revocar tokens al cerrar sesión y al eliminar una cuenta.
- Implementar limitación de intentos para autenticación y límites de tamaño/lote en el API.
- Mantener consultas SQL preparadas, validación estricta de JSON y límites de campos.
- Evitar incluir fotos o rutas locales `attachmentImagePath` en el payload. Una ruta local no existe en el otro teléfono. Los adjuntos requieren un servicio de archivos con autorización y política de borrado aparte.
- Añadir `DELETE /v1/account` autenticado, que elimine o anonimize los datos de la cuenta y revoque sus tokens; respaldar esta operación con una ruta de eliminación fuera de la app si lo exige la tienda.
- Definir retención, copias de seguridad del servidor, recuperación, contacto de privacidad y política pública antes del lanzamiento.

## 7. Estados visibles en la app

Mostrar el estado real, sin simular éxito:

- **Solo en este dispositivo**: cuenta remota no configurada.
- **Pendiente**: cambios locales esperando conexión.
- **Sincronizado**: último envío y descarga confirmados.
- **Error**: conservar tareas localmente y ofrecer “Reintentar”.
- **Sesión vencida**: solicitar iniciar sesión de nuevo.

La app nunca debe borrar una tarea local porque la petición HTTP falló. El borrado remoto y local deben distinguirse hasta que el servidor confirme.

## 8. Pruebas de integración y aceptación

### API y servidor

- Health check, registro duplicado, credenciales inválidas, token vencido y usuario inexistente.
- Lotes vacíos, límites de tamaño, JSON inválido, UUID inválido y tombstones.
- Confirmar que un usuario no puede leer ni modificar tareas de otra cuenta.
- Confirmar que borrar una cuenta revoca los tokens y elimina los registros conforme a la política.

### Android y sincronización

- Dos instalaciones, misma cuenta: crear en A y recibir en B; editar en B y recibir en A.
- Crear/completar/borrar offline y sincronizar al recuperar conexión.
- Forzar caída del servidor, timeout y modo avión; la app debe conservar y mostrar las tareas.
- Interrumpir una sincronización a mitad del lote y comprobar que el siguiente intento no duplica ni pierde tareas.
- Probar conflictos de edición, perfiles locales distintos, cambio de cuenta y sesión vencida.
- Verificar que imágenes locales no se presenten como sincronizadas.
- Revisar que los errores indiquen el estado sin revelar información privada.

## 9. Bloqueadores actuales

Para activar y probar la integración real hacen falta:

1. Dominio y URL HTTPS del servidor.
2. Base MySQL desplegada y secretos configurados en el servidor.
3. Revisión de las rutas y límites de producción.
4. Implementar el cliente Android, migraciones, almacenamiento seguro del token y trabajador de sincronización.
5. Agregar borrado remoto de cuenta y revocación de tokens.
6. Acceso a dos dispositivos o emuladores para las pruebas de sincronización.

Hasta cubrir esos puntos, ToDoList continúa siendo local-first y la transferencia de datos entre teléfonos no está disponible.
