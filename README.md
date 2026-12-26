# Wiki Unitec: API

API REST para publicar artículos con secciones, imágenes y descarga en PDF (APA 7).
Spring Boot 4, Java 17, PostgreSQL, JWT, Cloudinary y Brevo.

## Ejecutar en local

1. Crea una base vacía: `createdb wiki`
2. Copia `.env.example` como `.env`, complétalo y cárgalo (en Windows, desde Git Bash): `set -a; . ./.env; set +a`
3. Arranca: `mvn spring-boot:run`

Flyway crea las tablas y los roles `USER` y `ADMIN` al arrancar. Para tener el primer administrador, regístrate,
verifica tu correo y ejecuta en la base:

```sql
UPDATE users SET role_id = (SELECT id FROM roles WHERE name = 'ADMIN'), token_version = token_version + 1
 WHERE email = 'tu@correo.com';
```

## Base de datos existente

En una base que ya tiene tablas, Flyway da `V1` por aplicada y ejecuta las siguientes. `V2` agrega columnas y tablas,
marca como verificadas las cuentas que ya lo estaban y borra los códigos pendientes. `V4` corrige la vista del listado, que
repetía cada artículo una vez por sección. `V5` arregla las altas de cuentas y artículos, unifica los roles y cierra el
acceso a las tablas desde la API propia de Supabase. Haz un respaldo antes.
En Supabase usa la conexión directa o el *session pooler* (puerto 5432).

## Pruebas

```bash
mvn test
```

Las que necesitan PostgreSQL se omiten si no defines `TEST_DB_URL`, `TEST_DB_USERNAME` y `TEST_DB_PASSWORD`.
Usa una base desechable, nunca la de producción. En GitHub Actions se ejecutan todas.

## Endpoints

| Método y ruta | Acceso |
|---|---|
| `POST /api/auth/register`, `/verify`, `/resend-verification`, `/login`, `/reset-password` | Público |
| `POST /api/auth/logout` (cierra todas las sesiones) | Con sesión |
| `POST /api/emails/recover-password` | Público |
| `GET /api/articles?q=&page=&size=` | Público |
| `GET /api/articles/{id}`, `/{id}/pdf` | Público si está activo |
| `POST /api/articles` | Con sesión |
| `PUT`, `DELETE /api/articles/{id}` | Autor o administrador |
| `GET /api/articles/{id}/revisions`, `POST .../revisions/{revisionId}/restore` | Autor o administrador |
| `GET /api/articles/admin/all` (los que puedes editar: todos si eres administrador) | Con sesión |
| `GET /api/sections` | Con sesión |
| `POST /api/sections` | Autor o administrador del artículo |
| `POST /api/images/upload` (JPG, PNG, GIF o WebP, hasta 5 MB) | Con sesión |
| `GET /api/users/me`, `PUT /api/users/profile` | Con sesión |
| `/api/users/**` (el resto) | Administrador |
| `GET /actuator/health` | Público |

`GET /api/articles` sin `page` devuelve todos los artículos. Con `page` (desde 0) pagina, y el total va en la
cabecera `X-Total-Count`.

Los errores responden `{"error": "mensaje"}`; los de validación agregan `fields` con el detalle por campo.
401 significa que falta iniciar sesión; 403, que no hay permiso; 429, demasiados intentos (ver `Retry-After`).
