# Orbit API image: build with Maven on JDK 21, run on a slim JRE 21 as a non-root user.
# The jar is platform-independent, so Maven runs on the build machine's own platform (no slow emulation) even when
# the runtime image targets Arm64 (Graviton).
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package && cp target/*.jar /app.jar

FROM eclipse-temurin:21-jre
# uid/gid 10001 matches the EFS access point that holds uploads (STORAGE_DIR); 1000 is taken by the image's "ubuntu" user.
RUN groupadd --system --gid 10001 orbit && useradd --system --uid 10001 --gid orbit orbit \
    && mkdir -p /data/uploads && chown -R orbit:orbit /data
USER orbit
WORKDIR /app
COPY --from=build /app.jar app.jar
ENV PORT=8090 STORAGE_DIR=/data/uploads \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
