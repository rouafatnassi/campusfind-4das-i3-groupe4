# Image Docker du microservice MS1 User Management (atelier "Dockerisation d'un MS")
# 1) Generer le jar :   .\mvnw.cmd clean install -DskipTests
# 2) Construire l'image : docker build -t user-management-service .
FROM eclipse-temurin:17-jre
EXPOSE 8081
ADD target/user-management-service-0.0.1-SNAPSHOT.jar user-management-service.jar
ENTRYPOINT ["java", "-jar", "user-management-service.jar"]
