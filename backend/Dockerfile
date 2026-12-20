FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S bridge && adduser -S -G bridge bridge && chown bridge:bridge /app
COPY --from=build /build/target/bridge360.jar ./bridge360.jar
USER bridge
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "bridge360.jar"]
