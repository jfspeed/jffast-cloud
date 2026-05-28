FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/jpfast-system-service.jar app.jar
EXPOSE 7201
ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
