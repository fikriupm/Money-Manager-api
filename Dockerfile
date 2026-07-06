# syntax=docker/dockerfile:1

# ---- Build stage ----
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Resolve dependencies first for better layer caching
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Build the application
COPY src src
RUN ./mvnw clean package -DskipTests -B

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Run as a non-root user
RUN addgroup -S app && adduser -S -u 1001 -G app appuser
COPY --from=build /app/target/moneymanager-*.jar app.jar
USER appuser

EXPOSE 8080

# Liveness probe (doesn't depend on DB/Redis being reachable). wget ships in the
# alpine busybox. Generous start-period covers JVM + Spring context startup.
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/v1.0/actuator/health/liveness >/dev/null 2>&1 || exit 1

# Container-aware JVM ergonomics: use a share of the cgroup memory limit
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
