FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package*.json ./
RUN npm ci
COPY frontend .
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml .
COPY backend/src src
COPY --from=web /web/dist src/main/resources/static
RUN mvn -B -q package

FROM eclipse-temurin:21-jre
COPY --from=build /app/target/oms-1.0.0.jar /app.jar
USER 1000
ENTRYPOINT ["java","-XX:MaxRAMPercentage=70","-jar","/app.jar"]
