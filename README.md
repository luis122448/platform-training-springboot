![Logo del Projecto](./resources/logo.png)

# Despliegue del Backend de Platform Training

Repositorio con el código fuente y los scripts necesarios para el despliegue del servidor de API REST del proyecto Platform Training.

## Características
- Implementa doble capa de seguridad con Spring Security y JWT.
- API RESTFULL con autenticación JWT y Hateoas.
- Gestión de dependencias con Gradle.
- Automatización del despliegue con Docker y Docker-Compose.

## Repositorios Relacionados

### Repositorio Actual
- [Platform-Training-SpringBoot](https://github.com/luis122448/platform-training-springboot)

### Repositorios Relacionados

Repositorio referido al FRONTEND de la aplicación.
- [Platform-Training-Angular](https://github.com/luis122448/platform-training-angular)

## Configuración del Entorno

1. **Clonar el Repositorio**
    ```bash
        git clone https://github.com/luis122448/platform-training-springboot.git
    ```

2. **Ingresar al directorio del proyecto**

    ```bash
        cd platform-training-springboot
    ```

3. **Configurar las variables de entorno** (ver `dev-install.sh`; nada se escribe en archivos versionados)

    ```bash
        export POSTGRES_HOST=localhost POSTGRES_PORT=5432 POSTGRES_DATABASE=platform_training
        export POSTGRES_USERNAME=platform_training POSTGRES_PASSWORD=change-me
        export JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')"   # opcional
        export CORS_ALLOWED_ORIGINS="http://localhost:*"              # opcional
        bash dev-install.sh   # solo valida las variables
    ```

    El esquema y los datos iniciales viven en el repositorio `platform-training-postgres`.
    Health checks: `/app-project/actuator/health/liveness` y `/app-project/actuator/health/readiness`.
    Prueba E2E: `BASE_URL=http://localhost:8082/app-project ./scripts/smoke-test.sh`

## Despliegue en Producción

Para el despliegue en producción se ha utilizado Docker y Docker Compose, puede revisar el archivo docker-compose.yml para conocer los detalles de la configuración.
Asimismo no se olvide de modificar las variables de entono, en asi archivo .env

1. **Ejecutar el script de despliegue**

    ```bash
        sudo bash deploy.sh
    ```

## Contribuciones
Las contribuciones son bienvenidas. Siéntete libre de mejorar este proyecto, agregar nuevas características o corregir problemas identificados. Para contribuir, crea un Pull Request o abre un Issue.

## Licencia
Este proyecto está bajo la licencia MIT License.
