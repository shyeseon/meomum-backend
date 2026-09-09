FROM gradle:8.14-jdk21 AS builder

WORKDIR /workspace

COPY build.gradle.kts settings.gradle.kts gradle.properties ./
COPY src src

RUN gradle clean test --tests '*Test' bootJar --no-daemon

FROM eclipse-temurin:21-jre-noble

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system mumeom \
    && useradd --system --gid mumeom --home-dir /app --shell /usr/sbin/nologin mumeom

WORKDIR /app

COPY --from=builder --chown=mumeom:mumeom /workspace/build/libs/mumeom-backend.jar app.jar

USER mumeom
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
