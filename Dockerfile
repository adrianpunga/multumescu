FROM node:24-alpine AS frontend
WORKDIR /ui
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY domain/ domain/
COPY infrastructure/ infrastructure/
COPY exposition/ exposition/
COPY --from=frontend /ui/dist/ exposition/src/main/resources/static/
RUN sed -i 's/\r$//' mvnw && sh mvnw -B -Dmaven.test.skip=true clean package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/exposition/target/exposition-0.0.1-SNAPSHOT.jar app.jar
RUN install -d -o 10001 -g 10001 /app/listing-photos
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
