# Stage 1: build JAR
FROM docker.io/library/eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY gradle ./gradle
COPY gradlew build.gradle settings.gradle ./
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
COPY src ./src
RUN ./gradlew --no-daemon bootJar -x test && cp $(ls build/libs/*.jar | grep -v -- '-plain.jar' | head -n 1) app.jar

# Stage 2: run JAR
FROM docker.io/library/eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build --chown=10001:10001 /app/app.jar ./app.jar
USER 10001:10001
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]