FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app
# 注意：文件名必须与 jpfast-cloud-gateway/pom.xml 的 <finalName> 保持一致（jpfast-cloud-gateway）
COPY target/jpfast-cloud-gateway.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
