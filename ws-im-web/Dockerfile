# ===== 阶段 1：构建前端 =====
FROM node:20-alpine AS build
WORKDIR /app

# 先拷 package 文件，利用缓存层
COPY package*.json ./
RUN npm install

# 拷源码构建
COPY . .
RUN npm run build

# ===== 阶段 2：Nginx 托管 =====
FROM nginx:alpine

# 拷构建产物到 Nginx 默认目录
COPY --from=build /app/dist /usr/share/nginx/html

# 用自定义 nginx 配置（含 API 反代 + WebSocket）
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
