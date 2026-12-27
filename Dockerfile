# Build stage
FROM gradle:8.10-jdk17 AS build
WORKDIR /home/app
COPY build.gradle settings.gradle ./
COPY src ./src
RUN gradle bootJar --no-daemon -q

# Runtime stage (no credentials are baked in: configure via env at runtime)
FROM eclipse-temurin:17-jre
ENV TZ=America/Lima
RUN groupadd --system app && useradd --system --gid app --home-dir /app app
WORKDIR /app
COPY --from=build /home/app/build/libs/platform-training-1.0.0.jar /app/platform-training.jar
USER app
EXPOSE 8082
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/platform-training.jar"]
