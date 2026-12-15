FROM maven:3.9-eclipse-temurin-21

WORKDIR /app

# Dépendances résolues dans une couche à part : elles ne sont retéléchargées que si pom.xml change
COPY pom.xml .
RUN mvn dependency:go-offline

COPY src ./src

EXPOSE 8084

# spring-boot:run compile et lance les sources copiées dans l'image. Elles ne sont pas montées depuis
# l'hôte (voir docker-compose.yml) : après une modification du code, docker compose up --build.
CMD ["mvn", "spring-boot:run"]
