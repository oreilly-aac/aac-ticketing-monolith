# syntax=docker/dockerfile:1
#
# Sysops Squad M: multi-stage build.
#   Stage 1 builds the React UI and the Spring Boot jar with the Maven Wrapper
#           (Node is downloaded by the frontend-maven-plugin, so only a JDK is needed).
#   Stage 2 is a slim JRE image running as a numeric non-root user.
#
# Build locally:   docker build -t sysops-squad-m:latest .
# Retarget:        docker build -t ghcr.io/acme/sysops-squad-m:latest .

FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Copy the build descriptors first so dependency resolution is cached
# independently of source changes.
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY app/pom.xml app/pom.xml
COPY ui/pom.xml ui/pom.xml
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -ntp -pl app -am dependency:go-offline || true

COPY app app
COPY ui ui
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -DskipTests package \
 && cp app/target/sysops-squad-m.jar /workspace/app.jar

FROM eclipse-temurin:25-jre
LABEL org.opencontainers.image.title="Sysops Squad M" \
      org.opencontainers.image.description="Trouble-ticket modular monolith for Penultimate Electronics" \
      org.opencontainers.image.licenses="Apache-2.0"

WORKDIR /app
COPY --from=build /workspace/app.jar /app/app.jar

# Numeric uid:gid so Kubernetes runAsNonRoot can verify the user without a passwd lookup.
USER 1001:1001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
