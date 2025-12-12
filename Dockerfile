# Stage 1: Build stage - Compile and package the application
FROM maven:3.9.6-eclipse-temurin-17 AS build

# Set working directory
WORKDIR /app

# Copy pom.xml and download dependencies (layer caching optimization)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application (skip tests for faster build, tests run in Jenkins)
RUN mvn clean package -DskipTests

# Stage 2: Runtime stage - Create lightweight production image
FROM eclipse-temurin:17-jre-alpine

# Add metadata
LABEL maintainer="RentHub Team"
LABEL description="RentHub Backend Application"

# Create app user for security (non-root)
RUN addgroup -S spring && adduser -S spring -G spring

# Set working directory
WORKDIR /app

# Copy the JAR from build stage
COPY --from=build /app/target/renthub-backend-0.0.1-SNAPSHOT.jar app.jar

# Create uploads directory and set permissions
RUN mkdir -p /app/uploads/invoices /app/uploads/vehicles && \
    chown -R spring:spring /app

# Switch to non-root user
USER spring:spring

# Expose the application port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]

