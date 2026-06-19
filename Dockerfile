# syntax=docker/dockerfile:1

# ---- Build stage: compile and produce the executable boot jar ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Resolve dependencies first so they cache independently of source changes.
COPY gradlew ./
COPY gradle gradle
COPY settings.gradle.kts build.gradle.kts ./
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies || true

COPY src src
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
