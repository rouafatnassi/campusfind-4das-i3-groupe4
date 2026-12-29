# Image Docker du microservice API Gateway (atelier "Dockerisation d'un MS")
# 1) Generer le jar :   .\mvnw.cmd clean install -DskipTests
# 2) Construire l'image : docker build -t api-gateway .
FROM eclipse-temurin:21
EXPOSE 8090
ADD target/api-gateway-0.0.1-SNAPSHOT.jar api-gateway.jar
ENTRYPOINT ["java", "-jar", "api-gateway.jar"]
