# CareWise 居家养老智能咨询客服系统

面向社区居家养老场景的一体化咨询平台，把「AI 智能问答 + 人工客服转接 + 养老政策与知识库 + 健康档案」串成闭环，覆盖老人端微信小程序、客服工作台、管理后台三个入口。

## 功能概览

**老人端（微信小程序）**：账号注册与登录、文字提问、流式回答、转人工客服、咨询记录、养老政策浏览与收藏、消息通知、健康档案维护、饮食建议、热门问题。

**客服工作台**：在线状态与心跳上报、排队会话接入、会话消息实时收发、转人工接待、结束会话。

**管理后台**：用户与坐席管理、养老政策维护与下发、知识库审核维护、问答统计看板、热门问题排行、模型参数配置、系统设置。

## 技术栈

| 层次 | 技术 |
|---|---|
| 后端 | Spring Boot 3.3、MyBatis-Plus、Spring Security + JWT、SpringDoc、WebSocket |
| 数据库 | MySQL 8.0（InnoDB / utf8mb4） |
| 缓存与状态 | Redis（db0 缓存、db1 登录态与排队限流） |
| 前端 | Vue 3、Vite 5、Element Plus、Pinia、Vue Router、Axios、ECharts |
| 老人端 | 微信小程序原生开发 |
| AI 能力 | Ollama 本地大模型、ChromaDB 向量库、关键词 + 余弦相似度混合检索 |

## 目录结构

```
.
├─ eldercare-server/   Spring Boot 后端（auth / chat / agent / knowledge / policy / profile / notice / ai / system）
├─ eldercare-web/      Vue3 管理后台与客服工作台
├─ eldercare-mp/       微信小程序老人端
├─ sql/                建表脚本与演示数据
├─ scripts/            Windows 一键启动脚本
├─ 部署说明.md
├─ 开发文档.md
└─ 开发计划.md
```

## 快速开始

### 1. 环境要求

JDK 17+、Maven 3.8+、Node.js 18+、MySQL 8.0、Redis 6+。AI 问答可选安装 Ollama 与 ChromaDB，不装也能运行，系统会自动降级为 MySQL 关键词检索。老人端调试需要微信开发者工具。

### 2. 初始化数据库

```bat
scripts\init-db.bat root 你的MySQL密码
```

脚本会依次执行 `sql\eldercare.sql`（建库建表）和 `sql\eldercare-data.sql`（演示数据），可重复执行不会产生重复数据。

### 3. 启动 AI 服务（可选）

```bat
:: 本地大模型，默认 11434 端口
scripts\start-ollama.bat
ollama pull qwen2.5:7b
ollama pull bge-m3

:: 向量库，默认 8000 端口
scripts\start-chroma.bat
```

### 4. 启动后端

```bat
set DB_PASSWORD=你的MySQL密码
scripts\start-backend.bat
```

也可以在 `eldercare-server` 目录下执行 `mvn spring-boot:run`。启动后接口地址为 `http://localhost:8080`，接口文档为 `http://localhost:8080/swagger-ui.html`。

### 5. 启动前端

```bat
scripts\start-frontend.bat
```

浏览器打开 `http://localhost:5173`。如果 `127.0.0.1` 打不开，改用 `localhost`，Vite 默认只监听 IPv6 回环。

### 6. 运行老人端小程序

用微信开发者工具导入 `eldercare-mp` 目录，把 `api/index.js` 里的服务地址改成后端地址。模拟器用 `http://localhost:8080` 即可，真机调试需要改成电脑的局域网 IP，并确保手机与电脑在同一网络下。

## 默认账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | admin | 123456 |
| 客服坐席 | kf001 / kf002 | 123456 |
| 老人用户 | 13800000001 / 13800000002 / 13800000003 | 123456 |

## 服务端口

| 服务 | 端口 |
|---|---|
| 后端接口 | 8080 |
| 前端开发服务器 | 5173 |
| MySQL | 3306 |
| Redis | 6379 |
| ChromaDB | 8000 |
| Ollama | 11434 |

## 配置说明

后端配置集中在 `eldercare-server/src/main/resources/application.yml`，支持环境变量覆盖：

| 变量 | 默认值 | 说明 |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | 127.0.0.1 / 3306 / eldercare | 数据库连接 |
| `DB_USERNAME` / `DB_PASSWORD` | root / 空 | 数据库账号 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | 127.0.0.1 / 6379 / 空 | Redis 连接 |
| `JWT_SECRET` | 内置默认值 | 上线前务必替换 |
| `UPLOAD_PATH` | ./uploads | 本地上传目录 |

大模型与向量检索地址在后台「参数配置 - 模型设置」中维护，保存后热更新，无需重启；同时支持本地 Ollama 与第三方厂商模型。

## 关键设计

- Redis 双库分离：db0 放可淘汰缓存（热门问答、统计计数），db1 放登录态、排队和限流等状态数据。
- 检索采用关键词 + 余弦相似度混合打分，权重为 0.7 余弦 + 0.3 关键词。
- 向量服务或大模型不可用时自动降级为 MySQL 关键词检索，不中断问答流程，并提示转人工。
- 知识库审核通过、修改、删除或未命中转知识时，自动同步更新 ChromaDB 向量索引。
- 缓存按 Cache-Aside 模式实现，配合 TTL 随机抖动、延迟双删和空值占位，规避穿透、雪崩、击穿。

## 数据库

库名 `eldercare`，共 31 张表，字符集统一为 utf8mb4，不使用外键约束，状态字段统一用 tinyint。建表与演示数据都在 `sql` 目录。

## 相关文档

- [部署说明](部署说明.md)：环境准备、启动顺序与常见问题
- [开发文档](开发文档.md)：接口、模块与设计细节
- [开发计划](开发计划.md)：里程碑与任务拆解
