# Use an official OpenJDK runtime as a parent image
FROM eclipse-temurin:17-jre

# Set the working directory to /app
WORKDIR /app

# Copy the fat jar into the container at /app
# Assumes the jar is in the target directory and named something like socket-poc-*.jar
COPY target/socket-poc-*.jar app.jar

# Make port 8080 available to the world outside this container
# Although we are not using web, it's a good practice to declare exposed ports.
# The actual ports 10050-10060 are opened by the application itself.

# Run the jar file
ENTRYPOINT ["java","-jar","/app/app.jar"]
