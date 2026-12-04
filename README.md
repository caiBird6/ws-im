# WS-IM 即时通讯系统

一个前后端分离的**实时私聊 IM 系统**，支持好友管理、WebSocket 实时消息推送、在线状态联动、已读回执、消息撤回、表情收藏等功能。

> 技术栈：Spring Boot 4 + Vue 3 + WebSocket + MySQL + Redis，采用 Docker 容器化部署。

---

## ✨ 核心功能

### 用户
- 注册 / 登录（JWT 鉴权 + Redis 单点登录，改密码即旧 token 失效）
- 资料管理：头像上传（阿里云 OSS）、昵称、个性签名、地区
- 按账号搜索用户

### 好友
- 好友申请 / 同意 / 拒绝 / 删除
- **实时推送**：申请、同意、删除即时同步到对方，无需刷新
- 在线状态实时联动（绿点 + 「在线/离线」）
- 最后活跃时间（「刚刚活跃 / X分钟前活跃」）

### 消息
- 单聊私信（WebSocket 实时收发）
- 历史消息游标分页（`beforeId` 翻页，避免深分页性能问题）
- **已读回执**（对方点开，气泡冒出「已读」二字）
- **消息撤回**（2 分钟内可撤回，超时拒绝）
- 幂等防重复（`clientMsgId` 唯一键）
- 表情包：内置 Twemoji 贴图 + 用户自定义收藏

### 会话
- 会话列表、未读数、最后消息预览
- 删除会话（软删，双方独立）

---

## 🛠 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 4.1、MyBatis-Plus、WebSocket、JWT、Redis |
| 前端 | Vue 3、Vite 5、Pinia、Vue Router、Axios、Element Plus |
| 存储 | MySQL 8.0、Redis 7 |
| 部署 | Docker、Docker Compose、Nginx |

---

## 🚀 快速开始（本地开发）

### 环境要求
- JDK 17+
- Node.js 20+
- MySQL 8.0
- Redis 6+

### 1. 启动后端

```bash
cd ws-im-server
# 复制配置模板，填入你的 MySQL/Redis 密码
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
# 编译启动
mvn spring-boot:run
```

后端默认运行在 `http://localhost:8081`，context-path 为 `/api/v1`。

### 2. 启动前端

```bash
cd ws-im-web
npm install
npm run dev
```

前端运行在 `http://localhost:5173`，开发环境已配置代理到后端。

---

## 🐳 Docker 一键部署

```bash
# 1. 进入部署目录
cd deploy

# 2. 配置密码（复制模板）
cp .env.example .env
# 编辑 .env，填入你的数据库密码、OSS 密钥等

# 3. 一键启动（自动建表、构建前后端镜像）
docker compose up -d --build
```

启动后：
- 前端访问 `http://服务器IP`
- Nginx 反向代理 `/api` 到后端，前后端同域，WebSocket 已配置升级

### 容器架构

```
浏览器 → 前端(Nginx, 端口80) → /api 反向代理 → 后端(Spring Boot, 8081) → MySQL + Redis
```

---

## 📁 项目结构

```
WS-IM/
├── ws-im-server/          # 后端（Spring Boot）
│   ├── src/main/java/com/caibird/im/
│   │   ├── common/        # 统一响应 Result、异常处理、错误码枚举
│   │   ├── config/        # WebSocket、拦截器配置
│   │   ├── controller/    # REST 接口
│   │   ├── interceptor/   # JWT 鉴权拦截器
│   │   ├── mapper/        # MyBatis-Plus Mapper
│   │   ├── pojo/          # entity / dto / vo
│   │   ├── service/       # 业务逻辑
│   │   ├── util/          # JwtUtil、AliOssUtil、WsPushUtil
│   │   └── ws/            # WebSocket 连接管理、鉴权
│   └── Dockerfile         # 多阶段构建
├── ws-im-web/             # 前端（Vue 3 + Vite）
│   ├── src/
│   │   ├── api/           # Axios 封装 + 接口
│   │   ├── components/    # ChatPanel、Avatar 等组件
│   │   ├── stores/        # Pinia 状态（chat、user）
│   │   ├── utils/         # WebSocket 客户端封装
│   │   └── views/         # 页面
│   ├── nginx.conf         # Nginx 反代配置
│   └── Dockerfile         # Nginx 托管前端
└── deploy/                # Docker Compose 编排 + 建表 SQL
    ├── docker-compose.yml
    ├── init.sql           # 自动建表
    └── .env.example       # 环境变量模板
```

---

## 📊 性能压测

针对核心接口做了并发压测与调优（连接池从默认 10 提升到 30、Tomcat 线程 200→400）：

| 接口 | 10 并发 QPS | 说明 |
|------|-----------|------|
| 会话列表 | 262 | 调优后 ↑24% |
| 好友列表 | 507 | ↑7% |
| 未读总数 | 431 | — |
| 登录 | 13.3 | BCrypt 安全设计，较慢属正常 |

> 压测 200 并发 × 2000 请求全程 **0 失败 0 崩溃**。

---

## 🔒 安全说明

- 敏感信息（数据库密码、OSS 密钥）通过环境变量注入，不硬编码在代码
- `application-local.yml`、`.env` 已通过 `.gitignore` 排除，不进仓库
- 生产环境请务必修改默认 JWT 密钥和数据库密码
