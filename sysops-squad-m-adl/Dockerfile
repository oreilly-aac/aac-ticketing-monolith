# Sysops Squad M: multi-stage build. `docker build -t sysops-squad-m:latest .` is all that is needed.
#
# Stage 1 builds the React UI, stage 2 builds the Spring Boot jar with the Maven Wrapper (the UI
# build inside Maven is skipped because stage 1 already produced ui/dist), stage 3 is the slim
# runtime image that runs as a numeric non-root user.

# ---- Stage 1: UI ---------------------------------------------------------------------------
FROM node:24-alpine AS ui
WORKDIR /ui
COPY ui/package.json ui/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY ui/ ./
RUN npm run build

# ---- Stage 2: backend ----------------------------------------------------------------------
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Warm the dependency cache in its own layer so source changes do not re-download everything.
RUN ./mvnw -B -q -Dui.skip=true dependency:go-offline || true
COPY src src
COPY --from=ui /ui/dist ui/dist
RUN ./mvnw -B -Dui.skip=true -DskipTests package

# ---- Stage 3: runtime ----------------------------------------------------------------------
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
COPY --from=build /workspace/target/sysops-squad-m.jar /app/app.jar

# Numeric UID:GID so Kubernetes can verify runAsNonRoot without resolving a user name.
USER 1001:1001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
