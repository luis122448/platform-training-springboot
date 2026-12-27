![Logo del Projecto](./resources/logo.png)

# Platform Training - Backend

API REST de **Platform Training**, una academia online: módulos, cursos, clases en video, progreso por
usuario, comentarios y exámenes con calificación en el servidor.

## Demo en Vivo

**https://platform-training.bbg.pe**

Acceso demo: empresa `0000000001`, usuario `TEST`, contraseña `1073741824` (la tarjeta *Demo access* del login rellena el formulario y el código de verificación).

## Características
- Spring Boot 3.1 y Java 17, gestionado con Gradle.
- Spring Security con JWT (access 2 h / refresh 7 días) y código de verificación en dos pasos.
- Contexto de usuario por petición: cada usuario ve su propio progreso, votos e intentos.
- Exámenes: preguntas sin respuesta correcta, calificación en el servidor y límite de intentos.
- Comentarios con un voto por usuario y progreso de clases con reanudación.
- Spring Data JPA sobre PostgreSQL; el esquema vive en `platform-training-postgres`.
- Actuator con probes de liveness/readiness para Kubernetes; documentación OpenAPI en `/app-project/swagger-ui.html`.
- Imagen Docker multi-stage (Gradle → Temurin 17 JRE) sin credenciales embebidas.

## Repositorios Relacionados

### Repositorio Actual
- [platform-training-springboot](https://github.com/luis122448/platform-training-springboot)

### Repositorios Relacionados

- [platform-training-angular](https://github.com/luis122448/platform-training-angular) — Frontend: aplicación web (Angular 16 + Tailwind).
- [platform-training-postgres](https://github.com/luis122448/platform-training-postgres) — Base de datos: PostgreSQL 17 con esquema, datos demo y banco de preguntas.
- [platform-training-bash](https://github.com/luis122448/platform-training-bash) — Despliegue: manifiestos de Kubernetes, GitLab CI y scripts.

Los repositorios se publican en GitHub y en el grupo **Platform Training** de GitLab (`git.bbg.pe/platform-training`), donde corren los pipelines.

## Configuración del Entorno

1. **Clonar el Repositorio**
    ```bash
    git clone https://github.com/luis122448/platform-training-springboot.git
    cd platform-training-springboot
    ```

2. **Configurar las variables de entorno** (nada se escribe en archivos versionados)
    ```bash
    export POSTGRES_HOST=localhost POSTGRES_PORT=5432 POSTGRES_DATABASE=platform_training
    export POSTGRES_USERNAME=platform_training POSTGRES_PASSWORD=change-me
    export JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')"   # opcional
    export CORS_ALLOWED_ORIGINS="http://localhost:*"              # opcional
    bash dev-install.sh   # valida las variables
    ```

3. **Compilar y ejecutar**
    ```bash
    gradle bootJar && java -jar build/libs/platform-training-1.0.0.jar
    ```
    La API queda en `http://localhost:8082/app-project`.

4. **Prueba E2E**
    ```bash
    BASE_URL=http://localhost:8082/app-project ./scripts/smoke-test.sh
    ```
    El smoke test espera datos limpios; luego ejecute `src/scripts/maintenance/reset-demo.sql` del repositorio de base de datos.

## Despliegue en Producción

En cada push a `main`, GitLab CI construye la imagen, la publica en `harbor.bbg.pe/platform-training`
y actualiza el Deployment `springboot-deployment` del namespace `platform-training` (cluster local-ha).
Las variables (`POSTGRES_*`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`) llegan desde un ConfigMap y un Secret.

Con Docker Compose (variables en un `.env` no versionado):
```bash
docker compose up -d --build
```

## Contribuciones
Las contribuciones son bienvenidas. Siéntete libre de mejorar este proyecto, agregar nuevas características o corregir problemas identificados. Para contribuir, crea un Pull Request o abre un Issue.

## Licencia
Este proyecto está bajo la licencia MIT License.
