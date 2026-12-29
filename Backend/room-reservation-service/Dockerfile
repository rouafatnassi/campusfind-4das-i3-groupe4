FROM eclipse-temurin:21-jre
EXPOSE 8082
ADD target/room-reservation-service-0.0.1-SNAPSHOT.jar roomreservation.jar
ENTRYPOINT ["java", "-jar", "roomreservation.jar"]