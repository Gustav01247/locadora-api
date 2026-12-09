# =====================================================================
# Stage 1: Build da aplicação com Maven Wrapper e Eclipse Temurin 21
# =====================================================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copia configurações do Maven Wrapper e dependências do projeto
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Garante permissões de execução e conversão de quebras de linha Windows (CRLF) para Linux (LF)
RUN sed -i 's/\r$//' ./mvnw && chmod +x ./mvnw

# Baixa dependências para cache de camadas Docker
RUN ./mvnw dependency:go-offline -B

# Copia o código-fonte da aplicação
COPY src ./src

# Compila e empacota o JAR executável (pulando testes unitários nesta etapa)
RUN ./mvnw clean package -DskipTests

# =====================================================================
# Stage 2: Imagem final de execução mínima com usuário non-root
# =====================================================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Cria usuário e grupo de sistema sem privilégios de superusuário
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copia o JAR executável gerado no estágio de build com permissões do usuário da aplicação
COPY --from=builder --chown=appuser:appgroup /build/target/*.jar app.jar

# Define o usuário não-root para execução do processo
USER appuser

# Documenta a porta padrão de escuta da aplicação
EXPOSE 8080

# Variáveis padrão de ambiente da JVM para contêineres
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
