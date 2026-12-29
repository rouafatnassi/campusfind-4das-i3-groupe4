# Image Docker du microservice Eureka Server (atelier "Dockerisation d'un MS")
# 1) Generer le jar :   .\mvnw.cmd clean install -DskipTests
# 2) Construire l'image : docker build -t eureka-server .
FROM eclipse-temurin:21
EXPOSE 8761
ADD target/eureka-server-0.0.1-SNAPSHOT.jar eureka-server.jar
ENTRYPOINT ["java", "-jar", "eureka-server.jar"]
