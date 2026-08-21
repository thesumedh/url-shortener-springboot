# ============================================================
# Dockerfile — Multi-Stage Build for URL Shortener Service
# ============================================================

# STAGE 1: Build — compile and package the fat JAR
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

# STAGE 2: Runtime — lightweight JRE only image
FROM eclipse-temurin:17-jre-alpine AS runtime
RUN apk add --no-cache curl
RUN addgroup -S urlapp && adduser -S urlapp -G urlapp
USER urlapp
WORKDIR /app
COPY --from=builder /app/target/url-shortener-1.0.0.jar app.jar
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
