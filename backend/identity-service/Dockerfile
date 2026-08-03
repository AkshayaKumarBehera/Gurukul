# Build context must be backend/ (the reactor root), not identity-service/
# alone — this module depends on gurukul-common, which Maven resolves from
# the reactor, not a registry. e.g.:
#   docker build -f identity-service/Dockerfile -t gurukul/identity-service backend/

FROM eclipse-temurin:21-jdk AS build
WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY gurukul-common/pom.xml gurukul-common/pom.xml
COPY identity-service/pom.xml identity-service/pom.xml
# The root pom.xml lists every module — Maven parses the whole reactor's
# module list before resolving anything, even with -pl/-am scoping down to
# one target, so every OTHER module's pom.xml must exist here too (their
# src/ doesn't, and isn't needed for this stage). This includes e2e-tests —
# a real bug found only once the module count grew to 9 and this Dockerfile
# was actually rebuilt.
COPY core-service/pom.xml core-service/pom.xml
COPY hiring-service/pom.xml hiring-service/pom.xml
COPY talent-service/pom.xml talent-service/pom.xml
COPY search-service/pom.xml search-service/pom.xml
COPY comms-service/pom.xml comms-service/pom.xml
COPY verification-service/pom.xml verification-service/pom.xml
COPY billing-service/pom.xml billing-service/pom.xml
COPY e2e-tests/pom.xml e2e-tests/pom.xml
RUN ./mvnw -q -B -pl identity-service -am dependency:go-offline

COPY gurukul-common/src gurukul-common/src
COPY identity-service/src identity-service/src
RUN ./mvnw -q -B -pl identity-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

RUN addgroup --system gurukul && adduser --system --ingroup gurukul gurukul
COPY --from=build /build/identity-service/target/identity-service.jar app.jar
RUN chown gurukul:gurukul app.jar
USER gurukul

EXPOSE 8081
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-jar", "app.jar"]
