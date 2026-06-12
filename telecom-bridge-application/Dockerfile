FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY telecom-bridge-domain/pom.xml telecom-bridge-domain/pom.xml
COPY telecom-bridge-infrastructure/pom.xml telecom-bridge-infrastructure/pom.xml
COPY telecom-bridge-application/pom.xml telecom-bridge-application/pom.xml
COPY telecom-bridge-simulator/pom.xml telecom-bridge-simulator/pom.xml
COPY telecom-bridge-domain/src telecom-bridge-domain/src
COPY telecom-bridge-infrastructure/src telecom-bridge-infrastructure/src
COPY telecom-bridge-application/src telecom-bridge-application/src
RUN mvn -q -pl telecom-bridge-application -am package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/telecom-bridge-application/target/telecom-bridge-application-1.0.0-SNAPSHOT.jar app.jar
ENV JAVA_OPTS="-XX:+UseZGC -Xms512m -Xmx2g"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
