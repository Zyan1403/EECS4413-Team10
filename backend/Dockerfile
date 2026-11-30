# Builds and runs the Spring Boot backend. Used by docker-compose.yml (development) and
# docker-compose.prod.yml (production).

# ---- Stage 1: build the jar with the Maven wrapper (JDK 21) ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Download dependencies first. This layer is cached until pom.xml changes,
# so editing Java code doesn't re-download everything.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Tests are skipped here to keep image builds fast; run them with ./mvnw test (and in CI).
COPY src src
RUN ./mvnw -B -q package -DskipTests

# ---- Stage 2: run it on a small JRE-only image (Alpine, no JDK, no Maven) ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Don't run the app as root inside the container.
RUN addgroup -S estore && adduser -S -G estore -H estore

COPY --from=build --chown=estore:estore /app/target/*.jar app.jar
USER estore

# Size the heap from the container's memory limit rather than the host's, and restart cleanly
# (Docker's restart policy) instead of limping on after running out of memory.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

# /api/health answers 200 only when the database is reachable. start-period covers Flyway
# migrating a fresh database on first start. wget comes with Alpine (busybox).
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -q -O /dev/null http://localhost:8080/api/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
