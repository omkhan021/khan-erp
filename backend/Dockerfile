# ============================================================
# Khan Trader ERP - Backend Dockerfile
# Multi-stage build: Maven build → minimal JRE runtime
# Java 21 / Eclipse Temurin
# ============================================================

# ------------------------------------------------------------
# Stage 1: Build
# ------------------------------------------------------------
FROM eclipse-temurin:21-jdk-alpine AS builder

LABEL stage=builder

# Build arguments for cache busting and metadata
ARG BUILD_DATE=unknown
ARG VCS_REF=unknown
ARG MAVEN_OPTS="-Xmx1024m"

# Install Maven wrapper dependencies
RUN apk add --no-cache curl bash

WORKDIR /app

# ---- Copy Maven wrapper and root POM first for layer caching ----
COPY .mvn/ .mvn/
COPY mvnw .
COPY pom.xml .

# ---- Copy all module POMs for dependency resolution ----
COPY erp-core/pom.xml         erp-core/pom.xml
COPY erp-auth/pom.xml         erp-auth/pom.xml
COPY erp-gl/pom.xml           erp-gl/pom.xml
COPY erp-ap/pom.xml           erp-ap/pom.xml
COPY erp-ar/pom.xml           erp-ar/pom.xml
COPY erp-fa/pom.xml           erp-fa/pom.xml
COPY erp-mm/pom.xml           erp-mm/pom.xml
COPY erp-procurement/pom.xml  erp-procurement/pom.xml
COPY erp-sales/pom.xml        erp-sales/pom.xml
COPY erp-hr/pom.xml           erp-hr/pom.xml
COPY erp-training/pom.xml     erp-training/pom.xml
COPY erp-api/pom.xml          erp-api/pom.xml

# ---- Download dependencies only (cached layer) ----
RUN chmod +x mvnw && \
    ./mvnw -B dependency:go-offline \
           --no-transfer-progress \
           -q

# ---- Copy full source ----
COPY erp-core/        erp-core/
COPY erp-auth/        erp-auth/
COPY erp-gl/          erp-gl/
COPY erp-ap/          erp-ap/
COPY erp-ar/          erp-ar/
COPY erp-fa/          erp-fa/
COPY erp-mm/          erp-mm/
COPY erp-procurement/ erp-procurement/
COPY erp-sales/       erp-sales/
COPY erp-hr/          erp-hr/
COPY erp-training/    erp-training/
COPY erp-api/         erp-api/

# ---- Build all modules, skip tests (tests run in CI) ----
RUN ./mvnw -B package \
           -DskipTests \
           --no-transfer-progress \
           -q && \
    # Extract layers for Spring Boot layer jar (faster startup)
    java -Djarmode=layertools \
         -jar erp-api/target/*.jar extract \
         --destination erp-api/target/extracted

# ------------------------------------------------------------
# Stage 2: Runtime
# ------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runtime

# OCI / Docker Hub metadata
ARG BUILD_DATE=unknown
ARG VCS_REF=unknown
LABEL org.opencontainers.image.title="Khan Trader ERP Backend" \
      org.opencontainers.image.description="Spring Boot REST API for Khan Trader ERP" \
      org.opencontainers.image.created="${BUILD_DATE}" \
      org.opencontainers.image.revision="${VCS_REF}" \
      org.opencontainers.image.vendor="Khan Traders"

# Security: install curl for healthcheck, then create non-root user
RUN apk add --no-cache curl tzdata && \
    cp /usr/share/zoneinfo/Asia/Karachi /etc/localtime && \
    echo "Asia/Karachi" > /etc/timezone && \
    addgroup -S erp && \
    adduser  -S erp -G erp -h /app -s /sbin/nologin

WORKDIR /app

# Copy layered jar content for optimal Docker caching
COPY --from=builder --chown=erp:erp /app/erp-api/target/extracted/dependencies/          ./
COPY --from=builder --chown=erp:erp /app/erp-api/target/extracted/spring-boot-loader/    ./
COPY --from=builder --chown=erp:erp /app/erp-api/target/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=erp:erp /app/erp-api/target/extracted/application/           ./

# Ensure non-root user ownership
RUN chown -R erp:erp /app

USER erp

EXPOSE 8080

# Health check via Spring Actuator
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=5 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# JVM tuning:
#   UseContainerSupport  - respect cgroup memory limits
#   MaxRAMPercentage=75  - use up to 75% of container RAM for heap
#   ExitOnOutOfMemoryError - crash fast on OOM instead of degrading
#   UseZGC               - low-latency GC (available in JRE 21)
ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:+ExitOnOutOfMemoryError", \
    "-XX:+UseZGC", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-Dfile.encoding=UTF-8", \
    "-Duser.timezone=Asia/Karachi", \
    "org.springframework.boot.loader.launch.JarLauncher"]
