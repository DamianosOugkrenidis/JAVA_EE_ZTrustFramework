FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM quay.io/wildfly/wildfly:31.0.0.Final-jdk17
COPY --from=build /src/target/ztrust-risk.war /opt/jboss/wildfly/standalone/deployments/ROOT.war
EXPOSE 8080
