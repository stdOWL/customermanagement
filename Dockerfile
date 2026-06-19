# syntax=docker/dockerfile:1

# ---- Frontend stage: build the React SPA (same-origin) ----
FROM node:20-alpine AS frontend
WORKDIR /ui
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
# Empty base URL => the SPA calls /api on its own origin (served by the backend).
RUN VITE_API_BASE_URL="" npm run build

# ---- Build stage: compile and produce the executable boot jar ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Resolve dependencies first so they cache independently of source changes.
COPY gradlew ./
COPY gradle gradle
COPY settings.gradle.kts build.gradle.kts ./
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies || true

COPY src src
# Bundle the built SPA so the backend serves it from the same origin.
COPY --from=frontend /ui/dist src/main/resources/static
RUN ./gradlew --no-daemon clean bootJar -x test

# ---- Runtime stage: slim JRE, non-root ----
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app && useradd --system --no-create-home --gid app app

COPY --from=build /workspace/build/libs/*.jar app.jar
USER app
EXPOSE 8080

# Container-aware heap sizing.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

# Liveness only (excludes Redis): the container shouldn't be marked unhealthy if Redis flaps.
HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD curl -fsS http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
