# ====== Build Stage ======
FROM maven:3.9.5-eclipse-temurin-17 AS build-stage
WORKDIR /app

# 复制 pom.xml 并下载依赖
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 复制源码并构建 JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# ====== Run Stage ======
FROM eclipse-temurin:17-jre-jammy

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 创建非 root 运行用户
RUN groupadd -r appgroup && useradd -m -r -g appgroup appuser

WORKDIR /app

# 从构建阶段复制生成的 jar 文件
COPY --from=build-stage /app/target/*.jar app.jar

# 修改文件所有者
RUN chown appuser:appgroup app.jar

USER appuser

# JVM 参数优化
ENTRYPOINT ["java", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-Duser.timezone=Asia/Shanghai", \
  "-jar", "app.jar"]
