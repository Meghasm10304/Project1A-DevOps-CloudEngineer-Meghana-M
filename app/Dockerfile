# ---------- Stage 1: build ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy the POM first so dependency resolution is cached unless pom.xml changes
COPY pom.xml .
COPY src ./src

# Tests are executed by the CI pipeline (mvn verify); the image build only packages.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -DskipTests clean package

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:21-jre-alpine-3.24 AS runtime
RUN apk upgrade --no-cache

ARG GIT_SHA=unknown
LABEL org.opencontainers.image.title="novapay-payments-api" \
      org.opencontainers.image.description="NovaPay Digital Bank - simulated Payments API" \
      org.opencontainers.image.revision="${GIT_SHA}"

# Run as an unprivileged user
RUN addgroup -S novapay && adduser -S -G novapay novapay

WORKDIR /app
COPY --from=build --chown=novapay:novapay /workspace/target/novapay.jar /app/novapay.jar

# JAVA_OPTS can be overridden at runtime; GIT_SHA is surfaced at /actuator/info
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError" \
    GIT_SHA=${GIT_SHA}

USER novapay
EXPOSE 8080

# Readiness includes the database, so the container only becomes "healthy" when it can serve traffic.
HEALTHCHECK --interval=15s --timeout=3s --start-period=45s --retries=3 \
    CMD wget -q -O /dev/null "http://127.0.0.1:${SERVER_PORT:-8080}/actuator/health/readiness" || exit 1

# exec => the JVM is PID 1 and receives SIGTERM, enabling graceful shutdown
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/novapay.jar"]
