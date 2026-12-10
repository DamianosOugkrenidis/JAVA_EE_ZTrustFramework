FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY src ./src
RUN javac -d out src/main/java/org/ztrust/telecom/TelecomServer.java

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/out ./out
ENV ZT_REST_PORT=5001
EXPOSE 5001
USER 10001
ENTRYPOINT ["java", "--add-modules", "jdk.httpserver", "-cp", "/app/out", "org.ztrust.telecom.TelecomServer"]
