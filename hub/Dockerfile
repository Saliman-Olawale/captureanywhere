# 1. Build the application with the JDK
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src src
# Tests run in CI, not here: they need Docker.
RUN ./mvnw -B -ntp package -DskipTests && cp target/hub-*.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# 2. Run it with the JRE only
FROM eclipse-temurin:25-jre
WORKDIR /application
RUN useradd --system hub
USER hub
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./
# Memory settings for a 512 MB host (ADR-013)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-XX:+UseSerialGC", "-Xss512k", "-jar", "application.jar"]