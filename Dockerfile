# Faster Dockerfile: Just run the JAR
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Create uploads directory
RUN mkdir -p /app/uploads

# Copy the PRE-BUILT jar from your computer
# (We will build it on Windows and upload it)
COPY target/*.jar app.jar

# Set environment variables
ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
