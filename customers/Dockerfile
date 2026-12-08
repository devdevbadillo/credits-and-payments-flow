FROM eclipse-temurin:25-jdk AS builder
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn

RUN --mount=type=cache,target=/root/.m2,sharing=locked ["./mvnw", "dependency:go-offline"]

COPY src ./src

RUN --mount=type=cache,target=/root/.m2,sharing=locked ["./mvnw", "-DskipTests", "package"]

FROM builder AS extractor
WORKDIR /app

RUN cp target/*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

FROM eclipse-temurin:25-jre
WORKDIR /app

# Copiamos cada capa extraída en orden de menor a mayor frecuencia de cambio
COPY --from=extractor /app/extracted/dependencies/ ./
COPY --from=extractor /app/extracted/spring-boot-loader/ ./
COPY --from=extractor /app/extracted/snapshot-dependencies/ ./
COPY --from=extractor /app/extracted/application/ ./

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "application.jar"]