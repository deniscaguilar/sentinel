# syntax=docker/dockerfile:1

# Build: pom.xml copiado antes do código para cachear as dependências em uma
# camada separada (só invalida se o pom mudar, não a cada alteração de código).
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# Runtime: só o JRE, sem Maven/JDK completo.
FROM eclipse-temurin:25-jre-alpine AS runtime
RUN addgroup -S sentinel && adduser -S sentinel -G sentinel
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
# ./keys é onde o par de chaves RSA (RNF02) é gerado no primeiro start caso não
# exista — precisa existir e pertencer ao usuário não-root antes do volume ser
# montado (docker-compose monta um volume nomeado aqui para persistir entre restarts).
RUN mkdir -p /app/keys && chown -R sentinel:sentinel /app
USER sentinel

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
