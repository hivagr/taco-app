# syntax=docker/dockerfile:1

# ---- Base build stage: dependencies + sources ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Cache dependencies first, so source-only changes don't re-download them
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src

# ---- Test stage: docker build --target test ----
# CI runs the tests through this stage (works with Docker-in-Docker runners,
# where bind-mounting the workspace into `docker run` does not work).
FROM build AS test
RUN mvn -B test

# ---- Package stage (tests are gated by the CI test step) ----
FROM build AS package
RUN mvn -q -B -DskipTests package

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre
RUN useradd --system --create-home --uid 1001 taco
USER taco
WORKDIR /app
COPY --from=package /build/target/taco-app-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
