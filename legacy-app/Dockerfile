# Legacy App Dockerfile
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

# Copy parent pom and module pom
COPY pom.xml .
COPY legacy-app/pom.xml legacy-app/

# Download dependencies
RUN mvn dependency:go-offline -pl legacy-app -am

# Copy source
COPY legacy-app/src legacy-app/src

# Build
RUN mvn clean package -pl legacy-app -am -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create non-root user
RUN addgroup -g 1000 -S appgroup && \
    adduser -u 1000 -S appuser -G appgroup

# Copy built jar
COPY --from=build /app/legacy-app/target/legacy-app-*.jar app.jar

# Change ownership
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]