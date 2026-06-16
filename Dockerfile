FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

RUN useradd --system --create-home --uid 10001 appuser

COPY build/libs/*-all.jar /app/job-deployment-service.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/job-deployment-service.jar"]
