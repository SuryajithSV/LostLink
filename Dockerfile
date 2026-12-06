FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /project
COPY pom.xml .
COPY src src
RUN mvn -B -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /project/target/lostlink-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
