FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY server/pom.xml server/pom.xml
COPY server/src server/src
RUN mvn -f server/pom.xml clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV SERVER_PORT=8080
COPY --from=build /workspace/server/target/server-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
