# Online demo: mini app + backend in one container, fake Uzum server (dev profile).
# Used by render.yaml. Not for production.

# 1. Build the mini app from the e-seller-front repo
FROM node:22-alpine AS front
ARG FRONT_REPO=https://github.com/abdullohswe/e-seller-front.git
# Change to main once the e-seller-front PRs are merged.
ARG FRONT_REF=claude/project-thread-57p75r
RUN apk add --no-cache git
WORKDIR /front
RUN git clone --depth 1 --branch "$FRONT_REF" "$FRONT_REPO" . && npm ci && npm run build

# 2. Build the backend with the mini app inside (served at /)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN ./gradlew dependencies --no-daemon -q > /dev/null
COPY src src
COPY --from=front /front/dist src/main/resources/static
RUN find src/main/java -name '*.java' | wc -l && ./gradlew bootJar --no-daemon --console=plain && ls -la build/libs

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=dev
EXPOSE 8080
# Render gives DB_HOST / DB_PORT / DB_NAME; DATABASE_URL wins if set.
ENTRYPOINT ["sh", "-c", "export DATABASE_URL=${DATABASE_URL:-jdbc:postgresql://$DB_HOST:${DB_PORT:-5432}/$DB_NAME}; exec java -XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -jar app.jar"]
