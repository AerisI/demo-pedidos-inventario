# Etapa 1: compilacion
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
# Evita fallos por finales de linea CRLF si el repositorio se clono en Windows
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
# Capa cacheada de dependencias
RUN ./mvnw -q -B dependency:go-offline

COPY src src
RUN ./mvnw -q -B -DskipTests package

# Etapa 2: ejecucion
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system tienda && useradd --system --gid tienda --no-create-home tienda
COPY --from=build /workspace/target/*.jar app.jar
RUN chown tienda:tienda app.jar
USER tienda

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
