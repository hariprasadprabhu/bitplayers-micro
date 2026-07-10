FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/auction-service-1.0.0.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]

