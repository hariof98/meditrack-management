# syntax=docker/dockerfile:1.7

FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

RUN apt-get update \
 && apt-get install -y --no-install-recommends maven \
 && rm -rf /var/lib/apt/lists/*

# Copy manifest files first to improve layer caching
COPY pom.xml ./
COPY ui/package*.json ./ui/
RUN mvn -B -ntp dependency:go-offline

# Copy source and build backend + frontend bundle
COPY src ./src
COPY ui ./ui
RUN mvn -B -ntp clean package -DskipTests

FROM eclipse-temurin:25-jdk AS runtime
WORKDIR /app

COPY --from=build /app/target/meditrack-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]

