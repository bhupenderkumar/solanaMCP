# Multi-stage build for optimized image size
# Compatible with Hugging Face Spaces (uses port 7860)
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copy gradle wrapper and build files
COPY gradlew .
COPY gradle gradle
COPY build.gradle .
COPY settings.gradle .

# Make gradlew executable
RUN chmod +x ./gradlew

# Copy source code
COPY src src

# Build the application
RUN ./gradlew bootJar --no-daemon

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Hugging Face Spaces runs as user with UID 1000
RUN adduser -D -u 1000 user
USER user

# Copy the built JAR from builder stage
COPY --from=builder /app/build/libs/*.jar app.jar

# Hugging Face Spaces expects port 7860
EXPOSE 7860

# Set environment variables
ENV SERVER_PORT=7860
ENV SPRING_PROFILES_ACTIVE=prod
ENV SOLANA_RPC_URL=https://api.mainnet-beta.solana.com

# Run the application on port 7860 for HF Spaces
ENTRYPOINT ["java", "-Xmx512m", "-Xms256m", "-jar", "app.jar", "--server.port=7860"]
