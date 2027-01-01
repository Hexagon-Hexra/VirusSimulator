FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY backend/pom.xml backend/pom.xml
RUN mvn -f backend/pom.xml -B -q dependency:go-offline
COPY simulation/src simulation/src
COPY backend/src backend/src
RUN mvn -f backend/pom.xml -B -q package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/backend/target/virus-backend.jar app.jar
EXPOSE 7070
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
