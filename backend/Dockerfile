# syntax=docker/dockerfile:1.7

FROM maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml .
COPY src ./src

RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app

RUN addgroup --system nearjobs && \
    adduser --system --ingroup nearjobs nearjobs

COPY --from=build /workspace/target/*.jar app.jar

USER nearjobs

EXPOSE 8080

ENTRYPOINT ["java","-jar","app.jar"]
