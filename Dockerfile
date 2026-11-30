FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace
COPY gradlew gradlew.bat settings.gradle build.gradle ./
COPY gradle ./gradle
COPY src ./src
RUN --mount=type=cache,id=ted-gradle,sharing=locked,target=/root/.gradle \
    chmod +x gradlew && ./gradlew --no-daemon --max-workers=2 bootJar

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/build/libs/app.jar /app/app.jar
USER 10001
EXPOSE 8087
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
