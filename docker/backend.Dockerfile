# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY gradlew gradlew.bat settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
COPY services services

ARG SERVICE_MODULE
RUN chmod +x ./gradlew \
    && ./gradlew :services:${SERVICE_MODULE}:bootJar -x jar

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN apt-get update \
    && apt-get install --yes --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

ARG SERVICE_MODULE
COPY --from=build /workspace/services/${SERVICE_MODULE}/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
