FROM eclipse-temurin:21-jdk-noble AS build
WORKDIR /build/backend

# Maven이 ../content를 실행 JAR에 포함하도록 저장소의 상대 경로 유지
COPY backend/mvnw backend/pom.xml ./
COPY backend/.mvn .mvn
COPY backend/src/main src/main
COPY content ../content
RUN ./mvnw -B -ntp -Dmaven.test.skip=true package

FROM docker:29-cli AS docker-cli

FROM eclipse-temurin:21-jre-noble

WORKDIR /app

# 호스트 데몬에 요청하는 CLI만 포함
COPY --from=docker-cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=build /build/backend/target/*.jar app.jar

EXPOSE 9090

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
