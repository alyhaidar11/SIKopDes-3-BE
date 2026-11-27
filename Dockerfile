FROM docker.io/library/eclipse-temurin:25-jre
WORKDIR /app
COPY --chown=10001:10001 app.jar ./app.jar
USER 10001:10001
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]