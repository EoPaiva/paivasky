# Monte a partir da raiz do projeto: docker build -f servidor/Dockerfile .
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
ADD --checksum=sha256:2cbd119bf1961c28788310963dc80ba65f58cdeec1dd139c8bdb1240faa2c36f \
    https://repo1.maven.org/maven2/com/google/code/gson/gson/2.14.0/gson-2.14.0.jar /lib/gson.jar
COPY servidor/src servidor/src
COPY src/main/java/com/exemplo/paivapack/core src/main/java/com/exemplo/paivapack/core
# Do mod entram só as classes que o servidor usa
RUN javac --release 25 -encoding UTF-8 -proc:none -cp /lib/gson.jar -sourcepath servidor/src:src/main/java -d /app servidor/src/com/exemplo/paivasky/servidor/*.java

FROM eclipse-temurin:25-jre
COPY --from=build /app /app
COPY --from=build /lib/gson.jar /lib/gson.jar
COPY servidor/dados/tabelas.json /dados/tabelas.json
RUN chmod 644 /lib/gson.jar /dados/tabelas.json
USER 65534
CMD ["java", "-Xmx256m", "-XX:+UseSerialGC", "-XX:+ExitOnOutOfMemoryError", "-cp", "/app:/lib/gson.jar", "com.exemplo.paivasky.servidor.Main", "/dados/tabelas.json"]
