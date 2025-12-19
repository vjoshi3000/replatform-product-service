FROM tradeprintdevops/java17-gradle8-awscli AS build

ARG SENTRY_AUTH_TOKEN
ENV SENTRY_AUTH_TOKEN=$SENTRY_AUTH_TOKEN

WORKDIR app
COPY . .
COPY jfrog.properties /root/.gradle/gradle.properties
RUN ./gradlew clean build
RUN cp build/libs/product-service.jar app.jar
RUN chmod +x /opt/java/openjdk/bin/java

# Final image stage
FROM eclipse-temurin:17-jdk-alpine

# Copy the built JAR file from the build stage
COPY --from=build /workspace/app/app.jar /app.jar

# Expose port for the application
EXPOSE 8080

# Run the application
CMD ["java", "-jar", "/app.jar"]
