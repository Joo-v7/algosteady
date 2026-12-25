FROM docker:29-cli AS docker-cli

FROM eclipse-temurin:21-jre-noble

WORKDIR /app

# 호스트 데몬에 요청하는 CLI만 포함
COPY --from=docker-cli /usr/local/bin/docker /usr/local/bin/docker
COPY app.jar app.jar

EXPOSE 9090

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
