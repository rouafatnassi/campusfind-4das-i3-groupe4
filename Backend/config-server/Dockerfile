# Image Docker du microservice Config Server (atelier "Dockerisation d'un MS")
# 1) Generer le jar :   .\mvnw.cmd clean install -DskipTests
# 2) Construire l'image : docker build -t config-server .
FROM eclipse-temurin:17
EXPOSE 8888
ADD target/config-server-0.0.1-SNAPSHOT.jar config-server.jar
ENTRYPOINT ["java", "-jar", "config-server.jar"]
