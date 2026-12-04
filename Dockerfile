FROM eclipse-temurin:25-jdk AS build

WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN sh ./mvnw --batch-mode -DskipTests package

FROM eclipse-temurin:25-jre

WORKDIR /app
RUN useradd --system --uid 10001 --create-home appuser
COPY --from=build --chown=appuser:appuser /workspace/target/jobflow-1.0.0.jar /app/jobflow.jar
USER appuser

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/jobflow.jar"]
