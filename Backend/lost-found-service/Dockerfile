
FROM eclipse-temurin:21-jre

EXPOSE 8083

ADD target/lost-found-service-0.0.1-SNAPSHOT.jar lostfound.jar

ENTRYPOINT ["java", "-jar", "lostfound.jar"]
