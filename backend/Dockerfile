# Builds the image of one service:
#   docker build --build-arg SERVICE=identity-service -t healthtrail/identity-service .
#
# By default the build stage compiles every service at once and does not depend on SERVICE, so Docker Compose
# reuses it for all six images instead of compiling six times.
# On Railway each service builds alone: set both SERVICE and BUILD_ONLY to the service name
# (e.g. identity-service) so only that service is compiled. See docs/deployment.md.

FROM eclipse-temurin:21-jdk AS build
ARG BUILD_ONLY
WORKDIR /src
COPY . .
RUN chmod +x gradlew && ./gradlew "${BUILD_ONLY:+:${BUILD_ONLY}:}bootJar" --no-daemon --console=plain -x test

FROM eclipse-temurin:21-jre
ARG SERVICE
RUN test -n "$SERVICE" || (echo "Set the SERVICE build argument, e.g. identity-service" && exit 1)
RUN useradd --system --uid 10001 --no-create-home app
WORKDIR /app
COPY --from=build /src/${SERVICE}/build/libs/app.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
