FROM maven:3.9.11-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system shopflow && useradd --system --gid shopflow shopflow
COPY --from=builder /build/target/shopflow-api-1.0.0.jar app.jar
USER shopflow
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
