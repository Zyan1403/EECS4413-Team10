# Builds and runs the mock payment service. Used by docker-compose.yml.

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

# ---- Stage 2: run it on a smaller JRE-only image ----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Don't run the app as root inside the container.
RUN useradd --system --no-create-home payment
USER payment

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
