# Multi-stage build (Architecture doc, Prompt 4): a full JDK + Maven toolchain
# to compile, a minimal JRE to run — the shipped image has no compiler, no
# build cache, nothing beyond what's needed to execute the jar.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /build

# Cache dependency resolution separately from source changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline

COPY src/ src/
RUN ./mvnw -q -B clean package -DskipTests

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

RUN addgroup --system gurukul && adduser --system --ingroup gurukul gurukul
COPY --from=build /build/target/gurukul-api.jar app.jar
RUN chown gurukul:gurukul app.jar
USER gurukul

EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-jar", "app.jar"]
