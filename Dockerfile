# ---- Build Stage ----
FROM gradle:8.5-jdk17-alpine AS builder

WORKDIR /app

# Gradle 캐시 레이어 분리
COPY settings.gradle build.gradle ./
COPY domain/build.gradle domain/
COPY application/build.gradle application/
COPY infrastructure/build.gradle infrastructure/
COPY api/build.gradle api/

RUN gradle dependencies --no-daemon || true

# 소스 복사 및 빌드
COPY . .
#RUN gradle :api:bootJar --no-daemon -x test
RUN gradle test :api:bootJar --no-daemon

# ---- Runtime Stage ----
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# 보안: 비루트 유저
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

COPY --from=builder /app/api/build/libs/transfer-service.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
