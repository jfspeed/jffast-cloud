FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app
# 注意：文件名必须与 jpfast-cloud-flow/pom.xml 的 <finalName> 保持一致（jpfast-cloud-flow）
COPY target/jpfast-cloud-flow.jar app.jar
EXPOSE 7203
ENV JAVA_OPTS="-Xms512m -Xmx1024m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
