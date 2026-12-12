# Builds the image of one service:
#   docker build --build-arg SERVICE=identity-service -t healthtrail/identity-service .
# The build stage compiles every service at once and does not depend on SERVICE, so Docker Compose
# reuses it for all six images instead of compiling six times.
# On Railway, set a SERVICE variable on each service; Railway passes it in as the build argument.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
RUN chmod +x gradlew && ./gradlew bootJar --no-daemon --console=plain -x test

FROM eclipse-temurin:21-jre
ARG SERVICE
RUN test -n "$SERVICE" || (echo "Set the SERVICE build argument, e.g. identity-service" && exit 1)
RUN useradd --system --uid 10001 --no-create-home app
WORKDIR /app
COPY --from=build /src/${SERVICE}/build/libs/app.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
