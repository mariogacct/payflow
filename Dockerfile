# Multi-stage build: compile with JDK, run with a smaller JRE image.

# ----- Stage 1: build the Spring Boot jar -----
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

# Copy Maven wrapper and pom first so dependency download can be cached
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline

# Copy sources and package (tests already run outside the image build)
COPY src src
RUN ./mvnw -q -DskipTests package

# ----- Stage 2: runtime image (no JDK / Maven) -----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Take only the fat jar from the build stage
COPY --from=build /workspace/target/payflow-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
