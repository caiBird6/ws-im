# ===== 阶段 1：编译打包 =====
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 先只拷 pom.xml，利用 Docker 缓存层，依赖没变就不重新下载
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 再拷源码打包
COPY src ./src
RUN mvn clean package -DskipTests -B

# ===== 阶段 2：运行镜像（只装 JRE，瘦身）=====
FROM eclipse-temurin:17-jre
WORKDIR /app

# 从构建阶段把 jar 拷过来
COPY --from=build /app/target/*.jar app.jar

# 应用端口
EXPOSE 8081

# 启动
ENTRYPOINT ["java", "-jar", "app.jar"]
