FROM maven:3.9-eclipse-temurin-17

WORKDIR /app

# Camada de dependências separada: o cache só é invalidado quando o pom.xml muda
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src

ENV KARATE_ENV=docker \
    KARATE_OPTIONS="--tags ~@wip --tags ~@defeito-conhecido"

CMD ["sh", "-c", "mvn -B test -Dkarate.env=${KARATE_ENV} -Dkarate.options=\"${KARATE_OPTIONS}\""]
