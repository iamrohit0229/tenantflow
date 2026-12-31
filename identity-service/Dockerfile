# syntax=docker/dockerfile:1.7
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app
COPY pom.xml ./pom.xml
COPY common-security/pom.xml ./common-security/pom.xml
COPY config-server/pom.xml ./config-server/pom.xml
COPY eureka-server/pom.xml ./eureka-server/pom.xml
COPY api-gateway/pom.xml ./api-gateway/pom.xml
COPY tenant-service/pom.xml ./tenant-service/pom.xml
COPY identity-service/pom.xml ./identity-service/pom.xml
COPY billing-service/pom.xml ./billing-service/pom.xml
COPY audit-service/pom.xml ./audit-service/pom.xml
COPY common-security/src ./common-security/src
COPY identity-service/src ./identity-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -pl :identity-service -am package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/identity-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
