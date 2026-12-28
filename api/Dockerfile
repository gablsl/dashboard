# Stage 1: build the jar. Nothing from this stage ships, except what stage 2 copies.
FROM eclipse-temurin:26.0.2.1_1-jdk-noble AS build
WORKDIR /build

# Copied first because they rarely change, so Docker can reuse this layer
COPY gradlew build.gradle.kts settings.gradle.kts ./
COPY gradle gradle
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon --version

COPY src/main src/main
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar \
	&& cp build/libs/*.jar app.jar \
	&& java -Djarmode=tools -jar app.jar extract --layers --destination layers

# Stage 2: only the Java runtime and the application
FROM eclipse-temurin:26.0.2.1_1-jre-noble
WORKDIR /app

# Files belong to root and the process runs as "app", so it cannot change its own code
RUN useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin app

# Libraries change less often than our code, so they get their own layers
COPY --from=build /build/layers/dependencies/ ./
COPY --from=build /build/layers/spring-boot-loader/ ./
COPY --from=build /build/layers/snapshot-dependencies/ ./
COPY --from=build /build/layers/application/ ./

USER 10001

# Inside a container, 127.0.0.1 would block even Docker. Compose limits the published port instead.
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080

# The image has no curl, so bash opens the connection itself
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --start-interval=1s --retries=3 \
	CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /api/health HTTP/1.0\\r\\n\\r\\n' >&3 && grep -q '\"UP\"' <&3"]

# Heap uses at most 60% of the container limit. The rest is for threads and classes.
# On memory exhaustion the process stops, so Docker can restart it, instead of hanging.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-XX:+UseSerialGC", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
