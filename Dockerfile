FROM maven:3.9-eclipse-temurin-21-alpine AS dependencies
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw .
COPY pom.xml ./
RUN --mount=type=cache,id=products-mvn,target=/root/.m2/repository,sharing=locked \
    chmod +x mvnw && ./mvnw -B \
    -Dmaven.wagon.http.retryHandler.count=5 \
    -Dmaven.artifact.threads=2 \
    dependency:go-offline

FROM dependencies AS build
WORKDIR /app
COPY src/ src/
RUN --mount=type=cache,id=products-mvn,target=/root/.m2/repository,sharing=locked \
 ./mvnw -B verify -DskipTests  --no-transfer-progress

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
RUN addgroup -S product && adduser -S product -G product
COPY --from=build --chown=product:product /app/target/*.jar app.jar
USER product:product
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8081
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]