FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -B -q package

FROM eclipse-temurin:25-jre
COPY --from=build /app/target/oms-1.0.0.jar /app.jar
USER 1000
ENTRYPOINT ["java","-jar","/app.jar"]
