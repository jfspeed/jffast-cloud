<div align="center">

# 🌪️ 疾风 (jffast) Cloud

> 极速开发，如风而至 —— Spring Cloud 微服务版，零业务代码修改切换部署模式

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.1.3-blue)](https://spring.io/projects/spring-cloud)
[![Spring Cloud Alibaba](https://img.shields.io/badge/Spring%20Cloud%20Alibaba-2025.1.0.0-orange)](https://sca.aliyun.com/)
[![JDK](https://img.shields.io/badge/JDK-21-orange)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue)](LICENSE)

[快速开始](#快速开始) · [架构](#架构) · [服务清单](#服务清单) · [Docker 部署](#docker-部署) · [Nacos 配置](#nacos-配置) · [快速上手文档](docs/quickstart.md)

</div>

---

## 🌟 项目简介

疾风 Cloud 是疾风框架的**微服务版**，与疾风 Base 单体版**共享同一套业务代码**，仅切换启动入口即可在单体 ↔ 微服务之间无缝切换。

### 核心特性

| 特性 | 说明 |
|------|------|
| 🔄 **零代码切换** | 业务模块（`jffast-system` 等）以 Maven 依赖形式被 cloud-system 复用，业务代码只有一份 |
| ⚡ **虚拟线程** | 所有服务启用 `spring.threads.virtual.enabled=true`，JDK 21 原生协程 |
| 🛡️ **WebMVC Gateway** | 用 `spring-cloud-starter-gateway-server-webmvc` 而非 WebFlux，全同步编程模型，调试简单 |
| 🔐 **Sa-Token 鉴权** | 网关统一鉴权，通过 `X-User-Id` Header 传 UserContext，下游 `UserContextFilter` 验签并解析到 ThreadLocal |
| 📡 **Nacos 配置中心** | 共享配置 `jffast-common.yml`（可选导入）+ 各服务独立配置，热更新 |
| 🚦 **Sentinel 限流熔断** | 网关 + 服务双层限流，规则存 Nacos 动态推送；控制台为可选组件 |
| 🔍 **SkyWalking 全链路** | agent 注入式，OAP + UI + ES 通过 `--profile observability` 可选启用 |
| 📦 **Docker 一键启动** | `docker compose up -d --build --wait` 默认起 Nacos + MySQL + Redis + Gateway + System，MySQL 首启自动播种 |

### 与 Base 的关系

| 维度 | Base（单体） | Cloud（微服务） |
|------|:----------:|:--------------:|
| 启动入口 | `jffast-boot` | `jffast-cloud-gateway` + `jffast-cloud-system` |
| 业务代码 | `jffast-system` | 复用 Base `jffast-system`（`jffast-base/` 只读快照，零重复） |
| 配置中心 | `application.yml` | Nacos |
| 服务发现 | - | Nacos Discovery |
| 网关 | - | Spring Cloud Gateway WebMVC |
| 数据库 | MySQL（同一个库） | 默认与 Base 相同的库/表结构（`sql/` 同源） |
| 部署 | 单进程 | 多进程（compose / K8s） |
| 前端 | `jffast-ui` | 同一个 `jffast-ui`，只改 `VITE_API_URL=/api` 指向网关 |

**从 Base 迁移到 Cloud**：同一套库、同一套菜单与权限、同一个前端工程；把 `jffast-ui` 的接口前缀指向网关即可，业务模块无需改造。`jffast-base/` 是随版本发布的 Base 源码快照，请勿直接修改。

---

## 🏗️ 架构

> 服务拆分取舍：薄骨架 + `flow` 与 `system` 同库是刻意选择；`@SaCheckPermission` 仅在 `system` 进程内生效（原因见[常见坑](#常见坑与已知限制)）。

```
                              ┌─────────────────────┐
                              │   Nacos Config &    │
                              │   Discovery (8848)  │
                              └──────────┬──────────┘
                                         │
       客户端 ──── HTTP ────► ┌──────────▼──────────┐
                              │  jffast-cloud-      │
                              │  gateway (8080)     │   Sa-Token 鉴权
                              │  WebMVC + 虚拟线程   │   StripPrefix 路由
                              └──────────┬──────────┘
                                         │ X-User-Id Header
                  ┌──────────────────────┼──────────────────────┐
                  │                      │                      │
            ┌─────▼─────┐          ┌─────▼─────┐          ┌─────▼─────┐
            │ cloud-    │          │ cloud-    │          │ cloud-    │
            │ system    │          │ demo      │          │ flow      │
            │ (7201)    │          │ (7202)    │          │ (7203)    │
            └─────┬─────┘          └───────────┘          └───────────┘
                  │
       ┌──────────┴──────────┐
       │                     │
  ┌────▼────┐          ┌─────▼─────┐
  │  MySQL  │          │   Redis   │
  │  (3306) │          │   (6379)  │
  └─────────┘          └───────────┘

  可观测（可选，--profile observability）：
    Sentinel Dashboard (8858) ─── 规则存 Nacos
    SkyWalking OAP (11800)  ─── ES (9200) 存储
    SkyWalking UI  (8088)   ─── 链路可视化
```

---

## 📦 服务清单

| 服务 | 模块 | 端口 | 默认栈 | 说明 |
|------|------|:----:|:------:|------|
| **Gateway** | `jffast-cloud-gateway` | 8080 | ✅ | API 网关，Sa-Token 鉴权 + 路由转发 |
| **System Service** | `jffast-cloud-biz/jffast-cloud-system` | 7201 | ✅ | 系统管理微服务（复用 Base `jffast-system`） |
| **Flow Service** | `jffast-cloud-biz/jffast-cloud-flow` | 7203 | 可选（`--profile flow`） | 工作流微服务（Flowable 8 + 流程通知），与 system 同库 |
| **Demo Service** | `jffast-cloud-biz/jffast-cloud-demo` | 7202 | 不随 compose 启动 | 示例微服务模板 |
| **Cloud Common** | `jffast-cloud-common` | - | - | 公共模块（UserContext + UserContextFilter + SignatureUtil） |
| **Cloud Feign** | `jffast-cloud-feign` | - | - | Feign 客户端 + 请求头透传 |

### 基础设施

| 组件 | 端口 | 默认 | 说明 |
|------|:----:|:----:|------|
| Nacos | 8848（控制台 8849） | ✅ | 配置中心 + 服务发现（3.x 控制台端口映射到宿主 8849） |
| MySQL | 3306（仅 127.0.0.1） | ✅ | 业务数据库，首启自动播种 `sql/` 默认脚本 |
| Redis | 6379（仅 127.0.0.1） | ✅ | 缓存 + Sa-Token 会话 |
| Sentinel Dashboard | 8858（仅 127.0.0.1） | `--profile observability` | 限流规则可视化（可选，不启动不影响服务） |
| SkyWalking OAP / UI | 11800 / 12800 / 8088 | overlay + `--profile observability` | 链路追踪（可选） |
| Elasticsearch | 9200 | overlay + `--profile observability` | SkyWalking 存储 |

---

## 🚀 快速开始

> 更细的步骤与排错见 [docs/quickstart.md](docs/quickstart.md)。

### 前置条件

- JDK 21+、Maven 3.9+
- Docker + Docker Compose v2（`docker compose version` 可用）
- 部署脚本需要 `bash` 与 `openssl`（Windows 用 WSL / Git Bash；PowerShell 写法见 [docs/quickstart.md](docs/quickstart.md)）
- 可选：Node.js 22.22.1+（推荐 24 LTS；运行 `jffast-ui` 前端时需要，见其 `package.json` 的 `engines`）

### 1. 生成部署环境变量（一次）

```bash
cd jffast-cloud
bash deploy/init-env.sh
```

脚本会创建不入库的 `docker/.env`：随机生成 MySQL / Redis 口令、内部调用签名密钥、文件签名密钥、`NACOS_AUTH_TOKEN`，以及一对 RSA 登录密钥（`RSA_PRIVATE_KEY` / `RSA_PUBLIC_KEY` / `VITE_RSA_PUBLIC_KEY`）。
已有 `docker/.env` 时会跳过；加 `--force` 覆盖重生成。也可以手工 `cp docker/.env.example docker/.env` 后按文件注释逐项填写（`bash deploy/gen-rsa.sh` 生成密钥对）。

> RSA 公私钥必须成对：后端 `RSA_PRIVATE_KEY` 解密、前端 `VITE_RSA_PUBLIC_KEY`（或构建期注入）加密，不成对时服务能起、登录必失败。

### 2. 构建并一键启动（Nacos + MySQL + Redis + Gateway + System）

```bash
mvn clean package -DskipTests          # 应用镜像直接 COPY 各模块 target/*.jar，必须先打包
cd docker
docker compose up -d --build --wait    # 等到所有容器 healthy 才返回
```

- MySQL 数据卷为空时由 `deploy/seed-sql.sh` 自动以 utf8mb4 播种 `sql/` 下 3 个必选脚本（顺序：`system_sql.sql` → `flowable_schema/flowable_mysql_all.sql` → `system_init_data.sql`），无需手工导入；改 SQL 或需重置时 `docker compose down -v` 后重新 `up`。
- 需要示例模块 / AI 知识库：取消 `docker-compose.yml` 中 `04-demo_all.sql` / `05-ai_knowledge.sql` 两行注释（空卷首启生效），或按下方「数据库初始化」用 `InitDb.java`。
- `jffast-common.yml` 为 `optional:nacos:` 可选导入，不导入服务也能启动；需要统一日志级别、连接池等配置时在 Nacos 控制台新建（见 [Nacos 配置](#nacos-配置)）。
- 需要工作流服务：`docker compose --profile flow up -d --wait`（多起 Flow Service，端口 7203）。

### 3. 验证

| 检查项 | 地址 / 方式 |
|--------|-------------|
| Gateway 健康 | <http://localhost:8080/actuator/health> |
| System 路由（经网关） | <http://localhost:8080/api/sys/rsaPublicKey>（登录公钥，匿名可达，可证明网关 → System 链路通；`/api/sys/actuator/**` 不在网关匿名白名单，会返回 401） |
| Nacos 控制台 | <http://localhost:8849>（Nacos 3.x 控制台端口 8080 映射到宿主 8849） |
| 默认账号 | `admin` / `test1234`（`JFFAST_INIT_PASSWORD` 可覆盖，首次部署请修改） |

> 路径约定：网关前缀 = 下游路径第一段，`StripPrefix=1` 去掉 `/api` 后直接命中下游控制器（`/api/sys/**` → `/sys/**`、`/api/flow/**` → `/flow/**`、`/api/demo/**` → `/demo/**`、`/api/social/**` → `/social/**`、`/api/ws/**` → WebSocket）。各微服务**不要**设置 `server.servlet.context-path`。

### 4. 接前端（使用 `jffast-ui`）

前端不感知后端是单体还是微服务，只认 `VITE_API_URL` / `VITE_PROXY_TARGET`，**不改一行前端代码**：

```bash
# 先回到 jffast-cloud 仓库根（如果刚执行过上一步的 cd docker，先 cd ..）
# 与 jffast-cloud 并列 clone jffast-ui（不要放到 jffast-cloud 仓库内部）
git clone https://github.com/jfspeed/jffast-ui.git ../jffast-ui
cd ../jffast-ui && npm ci

# 新建 .env.cloud（不入库）
cat > .env.cloud <<'EOF'
VITE_API_URL=/api
VITE_PROXY_TARGET=http://localhost:8080
EOF

# 7201 是 Docker 栈里 System Service 的宿主直连端口，dev 显式换用 7211
npx vite --mode cloud --port 7211
```

打开 <http://localhost:7211>，账号 `admin` / `test1234`。

dev 代理由 `jffast-ui/vite.config.ts` 按这两个变量自动生成（`ws: true`，站内通知 WebSocket 走 `/api/ws`）；`/api/sys/file/view/{id}` 等文件直显路径也经同一条 `/api` 代理转发，无需额外 `/upload` 规则。
生产部署用 nginx 把 `/api` 反代到网关 8080（保留 `Upgrade` / `Host` 头），或使用下方「Docker 部署 → 前端栈」。

> **已有共用的 Nacos / MySQL / Redis（不跑 Docker）**：不用启动任何中间件容器，为项目建专用 Nacos namespace、独立 MySQL 库和独立 `REDIS_DATABASE`，按 [docs/quickstart.md 方式 C](docs/quickstart.md#方式-c接入已有中间件共用-nacos--mysql--redis) 配环境变量、`java deploy/InitDb.java` 初始化后直接启动 System 与 Gateway。

### 数据库初始化（不经 Docker 自动播种时）

- **本地 `InitDb.java`**（JDK 21 单文件源码，免编译）：

  ```bash
  cd jffast-cloud
  docker compose -f docker/docker-compose.yml up -d --wait mysql redis   # 仅起中间件
  set -a; . docker/.env; set +a        # 让 InitDb 读到 MYSQL_PASSWORD / MYSQL_DB
  java deploy/InitDb.java              # 默认导入 3 个必选脚本；--with-demo / --with-ai 追加可选脚本
  ```

  `InitDb` 默认连接 `127.0.0.1:3306`（`MYSQL_PASSWORD` / `MYSQL_DB` 环境变量或 `--host --port --user --password --db` 参数；`--sql-dir` 默认当前目录 `sql/`）；库中已有表时拒绝执行，需要重来先 `DROP DATABASE` 或 `--db <新库名>`；驱动查找与下载见 `java deploy/InitDb.java --help`。
- **手工 `mysql` 客户端**（务必带 `--default-character-set=utf8mb4`）：

  ```bash
  mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p -e "CREATE DATABASE IF NOT EXISTS jffast DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
  mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p jffast < sql/system_sql.sql
  mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p jffast < sql/flowable_schema/flowable_mysql_all.sql
  mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p jffast < sql/system_init_data.sql
  # 可选：sql/demo_all.sql、sql/ai_knowledge.sql
  ```

> `sql/` 与 Base 同源（`system_sql.sql` 含工作流业务表与 Flowable 配置表引用）；Flowable 引擎表 `flowable_mysql_all.sql` **必须**在首次启动前导入——缺表或空库时引擎走升级分支会启动失败。

---

## 🐳 Docker 部署

### 默认栈与可选 profile

```bash
cd jffast-cloud/docker

# 默认：Nacos + MySQL + Redis + Gateway + System
docker compose up -d --build --wait

# 追加工作流服务（Flow Service，7203）
docker compose --profile flow up -d --build --wait

# 追加 Sentinel 控制台（8858）；需在 docker/.env 里设置 SENTINEL_DASHBOARD=sentinel:8858 让应用连上它
docker compose --profile observability up -d
```

`--wait` 等到各容器 healthcheck 变 healthy 才返回（比 `ps | grep healthy` 可靠）。

**SkyWalking 全链路（可选）**：

```bash
python docker/skywalking/download-agent.py        # 首次下载 agent
docker compose -f docker/docker-compose.yml \
               -f docker/docker-compose.skywalking.yml \
               --profile observability up -d --build --wait
# UI：http://localhost:8088/skywalking
```

详见 [docker/skywalking/README.md](docker/skywalking/README.md)。

### Dockerfile

| 服务 | Dockerfile |
|------|-----------|
| Gateway | [docker/gateway.Dockerfile](docker/gateway.Dockerfile) |
| System Service | [docker/system-service.Dockerfile](docker/system-service.Dockerfile) |
| Flow Service | [docker/flow-service.Dockerfile](docker/flow-service.Dockerfile) |

应用镜像只 `COPY target/*.jar`，构建前须先 `mvn clean package -DskipTests`。

### 前端栈（可选）

```bash
# 与 jffast-cloud 并列 clone jffast-ui 后，在 jffast-cloud 根目录：
set -a; . docker/.env; set +a          # 取 VITE_RSA_PUBLIC_KEY（与后端同一对）
bash docker/build-web-image.sh         # 用 ../jffast-ui 构建 jffast-cloud-web:latest
docker compose -f docker/docker-compose.web.yml --env-file docker/.env up -d
# 访问：http://localhost:7205/
```

前端 nginx 反代 `BACKEND_UPSTREAM`（默认 `http://gateway:8080`）；前后端两栈共用固定名称 Docker 网络 `jffast-cloud-net`，web 容器经 Docker 内置 DNS 解析后端服务名 `gateway`。
镜像内 `VITE_API_URL` 固定为 `/api`、`VITE_PROXY_TARGET` 在构建期不需要；运行时反代目标由 `BACKEND_UPSTREAM` 控制，改它不用重建镜像。

### 端口暴露

- 网关 `8080` 对外发布；业务服务 `7201` / `7203` 只绑 `127.0.0.1`（仅供本机直连 actuator 排障），跨机访问一律走网关。
- Nacos（8848/8849/9848）、MySQL（3306）、Redis（6379）、Sentinel（8858）、SkyWalking 组件均只绑 `127.0.0.1`。
- 服务侧除内部签名外没有独立鉴权：`JFFAST_INTERNAL_SIGN_SECRET` 泄露后直连服务端口可绕过网关，请勿把业务端口暴露到局域网。
- Nacos 认证默认关闭（`NACOS_AUTH_ENABLE=false`）。生产开启时需同时设置 `NACOS_AUTH_ENABLE=true`、`NACOS_AUTH_IDENTITY_KEY/VALUE`，并让各服务的 `NACOS_USERNAME` / `NACOS_PASSWORD` 与服务端一致，否则服务注册会被拒（日志为 Nacos 403）。

---

## ⚙️ Nacos 配置

### 共享配置 `jffast-common.yml`

所有微服务通过 `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP` 引入此配置（`optional:` 必须保留：未发布该配置时服务照常启动）。内容示例见 [docker/nacos-config/jffast-common.yml](docker/nacos-config/jffast-common.yml)，如：

```yaml
logging:
  level:
    cn.jfspeed: info

sa-token:
  is-read-body: false
  is-read-cookie: false

spring:
  datasource:
    hikari:
      maximum-pool-size: 50
      minimum-idle: 10
```

> 不要使用 `spring.cloud.nacos.config.shared-configs`：在 Spring Cloud 2025 + Spring Cloud Alibaba 2025 下不会生效。

### 各服务独立配置

每个服务在 Nacos 上有独立 `data-id`：`{spring.application.name}.yml`（如 `jffast-system-service.yml`），按需覆盖 `application.yml` 中的配置项。

---

## 🚦 Sentinel 限流熔断

### 接入方式

Gateway 与 system-service 已引入 `spring-cloud-starter-alibaba-sentinel`，配置见各自 `application.yml`（`spring.cloud.sentinel`）：

- **Gateway**：本网关是 **Spring Cloud Gateway MVC**（servlet 栈），官方 `sentinel-spring-cloud-gateway-starter` 的 `gw-flow` 路由级限流覆盖不到它；由 `cn.jfspeed.gateway.config.SentinelGatewayFilter`（servlet Filter，先于任何 HandlerMapping）手工 `SphU.entry(requestURI)`，规则为普通 `rule-type: flow`，被限流返回 `429` JSON。
- **system-service**：方法级 + URL 级限流，规则分 `flow`（流控）与 `degrade`（熔断），URL 阻塞由 `SentinelConfig` 注册的 `BlockExceptionHandler` 统一返回错误 JSON。
- **控制台可选**：规则来源是 Nacos（`group = SENTINEL_GROUP`，`data-id = {spring.application.name}-{flow|degrade}-rules.json`），服务启动不依赖 Sentinel Dashboard；需要可视化时在 `docker/.env` 设置 `SENTINEL_DASHBOARD=sentinel:8858`，再 `docker compose --profile observability up -d` 起控制台（<http://localhost:8858>，默认账号 `sentinel / sentinel`），随后重启 gateway / system-service 让心跳连上控制台。

> **规则里的 `resource` 命名（易错点）**：两侧都以**请求路径**为资源名，但**前缀不同**——网关在 StripPrefix 之前计数，写带 `/api` 的原始路径（如 `/api/sys/login`）；服务侧收到的是去前缀后的路径（如 `/sys/login`）。写成 `GET:/sys/user/page` 这类带请求方法前缀的形式不会匹配，表现为配了规则却不生效。

```yaml
spring:
  cloud:
    sentinel:
      transport:
        dashboard: ${SENTINEL_DASHBOARD:127.0.0.1:8858}
      eager: true
      datasource:
        flow:
          nacos:
            server-addr: ${NACOS_ADDR:127.0.0.1:8848}
            group-id: SENTINEL_GROUP
            data-id: ${spring.application.name}-flow-rules.json
            data-type: json
            rule-type: flow
        degrade:
          nacos:
            server-addr: ${NACOS_ADDR:127.0.0.1:8848}
            group-id: SENTINEL_GROUP
            data-id: ${spring.application.name}-degrade-rules.json
            data-type: json
            rule-type: degrade
```

### 规则文件示例

示例文件见 [docker/nacos-config/sentinel/](docker/nacos-config/sentinel/)，在 Nacos 控制台以 `group = SENTINEL_GROUP` 新建对应 data-id 即可生效（不导入则没有限流规则，不影响启动）：

| data-id | 规则类型 | 示例 |
|---------|---------|------|
| `jffast-gateway-flow-rules.json` | 网关 URL 级流控（resource 带 `/api` 前缀） | [文件](docker/nacos-config/sentinel/jffast-gateway-flow-rules.json) |
| `jffast-system-service-flow-rules.json` | 服务级流控 | [文件](docker/nacos-config/sentinel/jffast-system-service-flow-rules.json) |
| `jffast-system-service-degrade-rules.json` | 服务级熔断 | [文件](docker/nacos-config/sentinel/jffast-system-service-degrade-rules.json) |

### 网关层 URL 级限流

`SentinelGatewayFilter` 以进入网关的原始请求路径为资源（如 `/api/sys/login`）；`/actuator/**` 与 `/error` 通过 `shouldNotFilter` 排除——健康检查被限流会让实例被误判不健康。被限流时返回：

```json
{"code":429,"msg":"请求过于频繁，请稍后再试"}
```

### 服务层方法级限流

```java
@SentinelResource(value = "queryUserPage", blockHandler = "handleBlock")
public PageRes<SysUser> page(...) { ... }

public PageRes<SysUser> handleBlock(..., BlockException ex) {
    throw new BusinessException("接口被限流，请稍后再试");
}
```

URL 级阻塞（如 `/sys/user/page`）由 `cn.jfspeed.system.service.config.SentinelConfig` 统一处理，返回对应 HTTP 状态码（429 流控 / 503 熔断 / 403 拒绝）的 JSON。

---

## 🔍 SkyWalking 全链路追踪

### 部署 OAP + UI + ES

```bash
# 与主 compose 合并，并启用 observability profile
python docker/skywalking/download-agent.py
docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml \
               --profile observability up -d
```

启动后访问 SkyWalking UI：<http://localhost:8088/skywalking>。

### Agent 注入

服务启动时加 `-javaagent`：

```bash
java -javaagent:/path/to/skywalking-agent.jar \
     -Dskywalking.agent.service_name=jffast-system-service \
     -Dskywalking.collector.backend_service=localhost:11800 \
     -jar jffast-cloud-system.jar
```

### 与 Base 的 Zipkin 关系

| 维度 | Base（单体） | Cloud（微服务） |
|------|-------------|----------------|
| 默认链路追踪 | Zipkin（`jffast.web.trace-id.enabled=true`） | SkyWalking（可选） |
| TraceId 注入 | `TraceIdFilter` 写 MDC + 响应头 `X-Trace-Id` | Agent 自动注入 / 网关透传 `X-Trace-Id` |
| 拓扑图 / JVM 监控 | 无 | SkyWalking 提供 |

两者不冲突，可并存；建议生产只用一个。部署细节见 [docker/skywalking/README.md](docker/skywalking/README.md)。

---

## 📦 模块结构

```
jffast-cloud/
├── pom.xml                          # Cloud 父 POM（聚合 jffast-base/ 与 Cloud 模块）
├── LICENSE                          # Apache License 2.0（覆盖本仓整体）
├── NOTICE                           # 第三方组件与许可声明
├── jffast-base/                     # Base 源码只读快照（随版本发布，请勿直接修改）
│   ├── jffast-bom/
│   ├── jffast-common/
│   ├── jffast-system/
│   ├── jffast-flow/                 # 工作流业务模块（由 jffast-cloud-flow 服务承载）
│   └── jffast-starter-*/            # mybatis / web / security / redis / log / file /
│                                    #   excel / social / oauth2-client / job / flowable
├── jffast-cloud-common/             # Cloud 公共（UserContext + 过滤器 + 签名）
├── jffast-cloud-feign/              # Feign 客户端 + Header 透传
├── jffast-cloud-gateway/            # API 网关（WebMVC + 虚拟线程）
├── jffast-cloud-biz/                # Cloud 业务服务聚合
│   ├── jffast-cloud-system/         # 系统管理微服务（复用 Base jffast-system）
│   ├── jffast-cloud-flow/           # 工作流微服务（Flowable 8 + 流程通知）
│   └── jffast-cloud-demo/           # 示例微服务模板
├── sql/                             # 数据库脚本（与 Base 同源）
├── deploy/                          # InitDb.java / gen-rsa.sh / seed-sql.sh / init-env.sh
├── docker/                          # Docker 编排
│   ├── docker-compose.yml           # 默认栈（Nacos/MySQL/Redis/Gateway/System）+ flow/observability profile
│   ├── docker-compose.skywalking.yml
│   ├── docker-compose.web.yml       # 可选前端栈
│   ├── gateway.Dockerfile / system-service.Dockerfile / flow-service.Dockerfile
│   ├── nacos-config/                # Nacos 共享配置与 Sentinel 规则样例
│   └── skywalking/                  # SkyWalking 部署与 agent 下载脚本
└── docs/                            # quickstart.md 等
```

---

## 🛠️ 开发新微服务

参考 `jffast-cloud-demo` 模板：

1. 在 `jffast-cloud-biz/` 下复制 `jffast-cloud-demo/`，重命名为 `jffast-cloud-{业务名}`
2. 包名 `cn.jfspeed.{业务名}`
3. 标准 CRUD 结构：`controller/` `service/` `mapper/` `entity/`
4. Entity 继承 `BaseEntity`，Service 继承 `BaseService`，Controller 继承 `BaseController`
5. 在 `jffast-cloud-biz/pom.xml` 加 module 声明
6. 在 Gateway `application.yml` 加路由规则（并同步白名单与限流资源名）
7. 启用虚拟线程：`spring.threads.virtual.enabled=true`
8. 配置 Nacos 共享配置：用 `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP` 引入 `jffast-common.yml`；同时确认本服务的 `spring.data.redis.database` 与其它服务一致（否则会话不通，表现为「登录 200 但业务接口恒 401」）
9. 在 `docker/` 下新增 `{name}-service.Dockerfile`（只 `COPY` 模块 `target/*.jar`，参考 `docker/flow-service.Dockerfile`），并在 `docker/docker-compose.yml` 补服务段（可参考 `flow-service` 的 profile 方式）

---

## 🧯 常见坑与已知限制

1. **同名 Bean → 启动失败**（Spring Boot 默认禁止 override）：Base 已提供的 Bean 不要重复声明。
2. **`shared-configs` 静默失效**：必须用 `spring.config.import: optional:nacos:...`。
3. **`sa-token.token-name` 与 Redis `database` 全服务一致**：不一致表现为登录 200、业务接口恒 401。
4. **非 system 服务 `@SaCheckPermission` 全拒**：权限链依赖 system 进程内能力，细粒度权限放 system 或走网关限权。
5. **网关白名单写未去前缀的原始 URI**；`jffast.cloud.auth.extra-excludes` 是逗号分隔字符串，不是 YAML 列表。
6. **compose 需要 `docker/.env`**：`MYSQL_PASSWORD` / `REDIS_PASSWORD` / `JFFAST_INTERNAL_SIGN_SECRET` / `JFFAST_FILE_SIGN_SECRET` / `NACOS_AUTH_TOKEN` / RSA 密钥对是必填项，缺失直接报错（`bash deploy/init-env.sh` 一次生成）；宿主机 `mvn spring-boot:run` 调试时先 `set -a; . docker/.env; set +a`，否则拿空口令连不上带密码的 Redis/MySQL。
7. **Flowable 表需在首次启动前导入**（默认 compose 自动播种已包含）：空库下 Flowable 8.0.0 走升级分支会启动失败。
8. **限流资源名两侧不同**：网关 = 带 `/api` 的原始 URI，服务 = StripPrefix 之后的路径。
9. **多实例**：进程内限流 / `@RateLimit` 需配合网关层限流；Quartz 定时任务多实例部署需数据库集群锁。
10. **Docker 镜像构建前先 `mvn clean package -DskipTests`**：Dockerfile 只 `COPY target/*.jar`。

---

## 📜 许可证

本仓库基于 [Apache License 2.0](LICENSE) 开源，许可证覆盖本仓整体（含 `jffast-base/` 中的 Base 代码）。

第三方组件及其许可声明见 [NOTICE](NOTICE)（含 Nacos、Sentinel、SkyWalking、MySQL Connector/J 等）。

---

## 🔗 相关仓库

- [jffast](https://github.com/jfspeed/jffast) —— 疾风 Base（单体后端）
- [jffast-ui](https://github.com/jfspeed/jffast-ui) —— 疾风前端（单体与微服务共用）

使用问题欢迎提 Issue；参与贡献请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。