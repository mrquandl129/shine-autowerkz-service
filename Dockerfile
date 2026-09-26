# Stage 1: Builder
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app

# Copy gradle config files
COPY gradlew build.gradle settings.gradle gradle.properties ./
COPY gradle ./gradle

RUN chmod +x ./gradlew
RUN ./gradlew dependencies --no-daemon || true

# Copy full source code
COPY . .

# COPY . . can overwrite the executable bit from the host filesystem.
RUN chmod +x ./gradlew

# Build jar file
RUN ./gradlew bootJar --no-daemon -x test

# Stage 2: Runner
FROM eclipse-temurin:17-jre-alpine

ENV TZ=Asia/Ho_Chi_Minh

# curl provides the HTTP probe used by the health check below.
RUN apk add --no-cache curl

# Copy the built jar file
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar

EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=5 \
    CMD curl --fail --silent http://127.0.0.1:8080/v3/api-docs >/dev/null || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
