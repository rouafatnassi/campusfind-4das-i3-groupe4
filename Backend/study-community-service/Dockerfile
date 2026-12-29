# Image Docker du microservice MS5 Study Community (atelier "Dockerisation d'un MS")
# 1) Generer le jar :   .\mvnw.cmd clean install -DskipTests
# 2) Construire l'image : docker build -t study-community-service .
FROM eclipse-temurin:21
EXPOSE 8085
ADD target/study-community-service-0.0.1-SNAPSHOT.jar study-community-service.jar
ENTRYPOINT ["java", "-jar", "study-community-service.jar"]
