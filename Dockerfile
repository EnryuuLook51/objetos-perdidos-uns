# --- Etapa 1: compilación con Maven y JDK 21 ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B clean package -DskipTests

# --- Etapa 2: ejecución solo con JRE 21 ---
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --create-home appuser && mkdir -p /app/data && chown appuser /app/data
COPY --from=build /app/target/objetos-perdidos-uns-1.0.0.jar app.jar
USER appuser

# Render indica el puerto en la variable PORT (por defecto 8080).
ENV PORT=8080
EXPOSE 8080

# Límites de memoria pensados para el plan gratis de Render (512 MB).
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:MaxMetaspaceSize=128m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["java", "-jar", "app.jar"]
