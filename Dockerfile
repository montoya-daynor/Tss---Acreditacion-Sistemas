# ==============================================================================
# Etapa 1: Build con Maven + JDK 21 (incluye empaquetado de producción Vaadin)
# ==============================================================================
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copiar primero el pom.xml para aprovechar la caché de dependencias de Docker
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copiar el código fuente y los bundles precompilados de Vaadin
COPY src ./src

# Compilar y empaquetar el JAR ejecutable en modo producción
RUN mvn clean package -Pproduction -DskipTests -B

# ==============================================================================
# Etapa 2: Runtime ligero con JRE 21
# ==============================================================================
FROM eclipse-temurin:21-jre
WORKDIR /app

# Copiar únicamente el JAR generado en la etapa anterior
COPY --from=build /app/target/tss-recoleccion-0.0.1-SNAPSHOT.jar app.jar

# Render inyecta la variable de entorno PORT (por defecto 10000; fallback 8082)
EXPOSE 8082

# Optimización de memoria para planes de 512 MB (Render Free) y arranque rápido
ENTRYPOINT ["sh", "-c", "java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom -Dserver.port=${PORT:-8082} -jar app.jar"]
