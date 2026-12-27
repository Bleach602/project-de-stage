# syntax=docker/dockerfile:1.7

# Construction : Maven + JDK 21, avec cache de dépendances BuildKit.
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /workspace

COPY pom.xml ./

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -DskipTests package \
    && JAR_FILE="$(find target -maxdepth 1 -type f -name '*.jar' ! -name '*.jar.original' | head -n 1)" \
    && test -n "$JAR_FILE" \
    && cp "$JAR_FILE" /workspace/app.jar

# Exécution : JRE uniquement, utilisateur non privilégié.
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# pg_dump est utilisé par le module de sauvegarde PostgreSQL de l'application.
RUN apk add --no-cache postgresql16-client \
    && addgroup -S spring \
    && adduser -S -D -H -h /home/spring -s /sbin/nologin -G spring spring \
    && mkdir -p /app/uploads /home/spring/.iffpo/storage \
    && chown -R spring:spring /app /home/spring

COPY --from=build --chown=spring:spring /workspace/app.jar /app/app.jar

ENV HOME=/home/spring

USER spring:spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
