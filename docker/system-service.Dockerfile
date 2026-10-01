FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app
# 注意：文件名必须与 jffast-cloud-system/pom.xml 的 <finalName> 保持一致（jffast-cloud-system）
COPY target/jffast-cloud-system.jar app.jar
EXPOSE 7201
ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
