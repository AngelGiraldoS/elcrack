# syntax=docker/dockerfile:1
FROM maven:3.10.2-eclipse-temurin-27-alpine AS build
WORKDIR /src
COPY .mvn .mvn
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B dependency:go-offline
COPY src src
# Las pruebas corren en CI y con ./mvnw verify: necesitan Docker para Testcontainers.
RUN --mount=type=cache,target=/root/.m2 mvn -q -B package -DskipTests -Dcyclonedx.skip=true \
    && java -Djarmode=tools -jar target/shop-1.0.0.jar extract --layers --launcher --destination /layers

FROM eclipse-temurin:21-jre-alpine
RUN apk upgrade --no-cache && addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app
COPY --from=build /layers/dependencies/ ./
COPY --from=build /layers/spring-boot-loader/ ./
COPY --from=build /layers/snapshot-dependencies/ ./
COPY --from=build /layers/application/ ./
USER 10001:10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=5 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
