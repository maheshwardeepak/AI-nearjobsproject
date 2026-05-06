# syntax=docker/dockerfile:1.7
# =====================================================================
# NearJobs backend - multi-stage Dockerfile
# Stage 1: build (Maven + Eclipse Temurin JDK 17)
# Stage 2: runtime (Eclipse Temurin JRE 17, non-root user)
# =====================================================================

ARG JDK_IMAGE=eclipse-temurin:17-jdk
ARG JRE_IMAGE=eclipse-temurin:17-jre

# ---------- Build stage ----------
FROM ${JDK_IMAGE} AS build
WORKDIR /workspace

# Cache dependencies first for faster rebuilds.
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline -DskipTests || true

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -DskipTests package \
 && cp target/nearjobs-backend.jar /workspace/app.jar

# ---------- Runtime stage ----------
FROM ${JRE_IMAGE} AS runtime
WORKDIR /app

RUN addgroup --system nearjobs && adduser --system --ingroup nearjobs nearjobs
COPY --from=build --chown=nearjobs:nearjobs /workspace/app.jar /app/app.jar

ENV JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"
EXPOSE 8080

USER nearjobs
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
