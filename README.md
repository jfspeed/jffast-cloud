<div align="center">

# 🌪️ 疾风 (jffast) Cloud

> 极速开发，如风而至 —— Spring Cloud 微服务版，零业务代码修改切换部署模式

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.1.3-blue)](https://spring.io/projects/spring-cloud)
[![Spring Cloud Alibaba](https://img.shields.io/badge/Spring%20Cloud%20Alibaba-2025.1.0.0-orange)](https://sca.aliyun.com/)
[![JDK](https://img.shields.io/badge/JDK-21-orange)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue)](LICENSE)

[快速开始](#快速开始) · [架构](#架构) · [服务清单](#服务清单) · [Docker 部署](#docker-部署) · [Nacos 配置](#nacos-配置)

</div>

---

## 🌟 项目简介

疾风 Cloud 是疾风框架的**微服务版**，与 Base / Pro 单体版**共享同一套业务代码**，仅切换启动入口即可在单体 ↔ 微服务之间无缝切换。

### 核心特性

| 特性 | 说明 |
|------|------|
| 🔄 **零代码切换** | 业务模块（jffast-system）以 Maven 依赖形式被 cloud-system 复用，单体改一行 Cloud 受益 |
| ⚡ **虚拟线程** | 所有服务启用 `spring.threads.virtual.enabled=true`，JDK 21 原生协程 |
| 🛡️ **WebMVC Gateway** | 用 `spring-cloud-starter-gateway-server-webmvc` 而非 WebFlux，全同步编程模型，调试简单 |
| 🔐 **Sa-Token 鉴权** | 网关统一鉴权，通过 `X-User-Id` Header 传 UserContext，下游 `UserContextFilter` 解析到 ThreadLocal |
| 📡 **Nacos 配置中心** | 共享配置 `jffast-common.yml` + 各服务独立配置，热更新 |
| 🚦 **Sentinel 限流熔断** | 网关 + 服务双层限流，规则存 Nacos 动态推送 |
| 🔍 **SkyWalking 全链路** | agent 注入式，OAP + UI + ES 一键 docker-compose 部署 |
| 📦 **Docker 一键启动** | `docker compose up -d` 含 Nacos + MySQL + Redis + Gateway + System |

### 与 Base / Pro 的关系

| 维度 | Base（单体） | Pro（单体增强） | Cloud（微服务） |
|------|:----------:|:--------------:|:--------------:|
| 启动入口 | `jffast-boot` | `jffast-pro-boot` | `jffast-cloud-gateway` + `jffast-cloud-system` |
| 业务代码 | `jffast-system` | `jffast-system` + Pro 增强 | 复用 Base `jffast-system`（零重复） |
| 配置中心 | application.yml | application.yml | Nacos |
| 服务发现 | - | - | Nacos Discovery |
| 网关 | - | - | Spring Cloud Gateway WebMVC |
| 部署 | 单进程 | 单进程 | 多进程 + K8s 推荐 |
| 开源协议 | Apache 2.0 | 闭源商用 | Apache 2.0（**仅基础框架**） |

> ⚠️ **两个维度是正交的，不要误解为包含关系**：Base / Pro / Cloud 的差异是**部署形态**
> （单体 vs 微服务），而「商业能力」是另一条轴。Cloud 开源仓**不包含** Pro 的商业模块。

### 开源版包含什么，Pro 商业能力怎么拿

开源的是**基础框架骨架**——拿到即可独立开发、独立上线：

| ✅ 开源版包含 | ❌ 不包含（Pro 商业能力） |
|---|---|
| Spring Cloud Gateway 网关（Sa-Token 鉴权 + 路由转发） | 多租户隔离 `jffast-starter-tenant` |
| Nacos 配置中心 + 服务发现 | 数据权限增强 `jffast-starter-data-scope` |
| Sentinel 限流熔断（网关 + 服务双层） | AI 大模型 / AI 视觉 `jffast-starter-ai` / `-ai-vision` |
| SkyWalking 全链路追踪 | 页面设计器 `jffast-starter-page-design` |
| 服务间 HmacSHA256 内部验签（`X-User-Sign`） | OAuth2 授权服务器 `jffast-starter-oauth2-server` |
| Base 全部业务能力（用户 / 角色 / 菜单 / 部门 / 字典 / 日志 / 通知 / 工作流…） | 企业社交登录（企微 / 钉钉）`jffast-starter-social-pro` |
| 示例微服务模板 `jffast-cloud-demo` | 短信（阿里云 / 腾讯云）`jffast-starter-sms` |
| Docker 一键编排 | 安全策略（密码策略 / IP 白名单 / 登录限制）`jffast-starter-security-policy` |
|  | Pro 前端页面（短信服务 / 安全策略 / 多租户配置等） |

**购买 Pro 商业授权后**，即可把上述商业能力移植到本仓库（或你的派生仓库）：

1. 向作者获取授权与 Pro 源码；
2. 运行交付脚本 `sync-pro-to-cloud.ps1`——它会把商业模块拷到 `jffast-pro-starters/`、改写 pom parent、
   登记到顶层 pom，并**生成一份交付 runbook**（含每个模块该装到哪个服务、单体 yml 配置原文、
   网关路由与白名单片段、建表顺序、交付后验证清单）；
3. 按 runbook 完成 4 层人工步骤：**服务依赖接线 → 配置拆到各服务 / Nacos → 网关路由与白名单 → 执行建表 SQL**；
4. 编译启动并冒烟验证。

> **为什么不能「一键完成」**：Pro 是单体（一份 yml、一个进程），Cloud 是微服务（多服务、多份 Nacos 配置）。
> 「哪个商业模块放到哪个微服务」是**架构决策**，取决于你的业务划分，脚本无法替你决定；
> 它负责机械且可验证的部分，架构决策以 runbook 形式交给人。
>
> 另需注意：本仓库是**后端**工程。若你还需要 Pro 的页面，要一并解决前端承载
> （复用 Pro 前端把 `VITE_API_URL` 指向网关，或自建 cloud 前端工程）。

---

## 🏗️ 架构

> 服务拆分取舍见工作区 ADR `_infra/docs/ADR-Cloud分布式单体取舍-2026-10-01.md`
> （薄骨架 + flow 与 system 同库是刻意选择；`@SaCheckPermission` 仅 system 进程内生效）。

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
            │ system    │          │ demo      │          │ ...其他   │
            │ (7201)    │          │ (7202)    │          │ 服务      │
            └─────┬─────┘          └───────────┘          └───────────┘
                  │
       ┌──────────┴──────────┐
       │                     │
  ┌────▼────┐          ┌─────▼─────┐
  │  MySQL  │          │   Redis   │
  │  (3306) │          │   (6379)  │
  └─────────┘          └───────────┘

  可观测：
    Sentinel Dashboard (8858) ─── 规则存 Nacos
    SkyWalking OAP (11800)  ─── ES (9200) 存储
    SkyWalking UI  (8088)   ─── 链路可视化
```

---

## 📦 服务清单

| 服务 | 模块 | 端口 | 说明 |
|------|------|:----:|------|
| **Gateway** | `jffast-cloud-gateway` | 8080 | API 网关，Sa-Token 鉴权 + 路由转发 |
| **System Service** | `jffast-cloud-biz/jffast-cloud-system` | 7201 | 系统管理微服务（复用 Base jffast-system） |
| **Demo Service** | `jffast-cloud-biz/jffast-cloud-demo` | 7202 | 示例微服务模板 |
| **Cloud Common** | `jffast-cloud-common` | - | 公共模块（UserContext + UserContextFilter） |
| **Cloud Feign** | `jffast-cloud-feign` | - | Feign 客户端 + 请求头透传 |

### 基础设施

| 组件 | 端口 | 说明 |
|------|:----:|------|
| Nacos | 8848 | 配置中心 + 服务发现 |
| MySQL | 3306 | 业务数据库 |
| Redis | 6379 | 缓存 + Sa-Token 会话 |
| Sentinel Dashboard | 8858 | 限流规则可视化（可选） |
| SkyWalking OAP | 11800 | 链路后端 |
| SkyWalking UI | 8088 | 链路可视化（默认 8080 与 Gateway 冲突，映射到 8088） |
| Elasticsearch | 9200 | SkyWalking 存储 |

---

## 🚀 快速开始

### 前置条件

- JDK 21+
- Maven 3.9+
- Docker + Docker Compose
- 已编译 Base 版（`cd jffast && mvn clean install -DskipTests`）

### 1. Docker 一键启动基础设施

```bash
cd jffast-cloud/docker
# 先准备环境变量：compose 里 `${VAR:?}` 的项缺失会直接报错（部署期 fail-fast）
cp .env.example .env && vi .env
#   MYSQL_PASSWORD / REDIS_PASSWORD / JFFAST_INTERNAL_SIGN_SECRET：任意非空值即可（本机演示）
#   RSA_PRIVATE_KEY / RSA_PUBLIC_KEY：登录密码加密传输用，必须自行生成——
#     bash ../../jffast/deploy/gen-rsa.sh   # 一次生成，输出后端两行 + 前端一行
#     （前端镜像构建期会拒绝仓库里公开的示例公钥，不能沿用 yml 里的开发默认值）
docker compose up -d   # 启动 Nacos + MySQL + Redis
```

等待约 30 秒，确认 Nacos 控制台（http://localhost:8848/nacos）能访问。

> **基础设施端口默认只绑 127.0.0.1**：Nacos / MySQL / Redis / Sentinel 都写成
> `127.0.0.1:<host>:<container>`，对外发布的只有网关 8080 和两个业务服务的 7201 / 7203。
> 这是有意的——MySQL / Redis / Nacos 的镜像默认几乎没有认证，暴露到局域网等于把数据库和配置中心
> 开放给同网段任何设备。**业务服务的 ports 只为方便直连 actuator 排障**，生产要么删掉这两条，
> 要么同样加 `127.0.0.1:` 前缀：服务本身除签名校验外没有独立鉴权，`JFFAST_INTERNAL_SIGN_SECRET`
> 一旦泄露，直连 7201 就绕过了网关的 token 校验。
>
> **Nacos 认证默认关闭**（`NACOS_AUTH_ENABLE` 默认 `false`）。本目录的 `application.yml` 里客户端
> 凭据走 `${NACOS_USERNAME:nacos}` / `${NACOS_PASSWORD:nacos}`，与「默认关闭 + 默认 nacos/nacos」配套；
> 生产环境把 `NACOS_AUTH_ENABLE=true` 与 `NACOS_AUTH_TOKEN` / `NACOS_AUTH_IDENTITY_VALUE` 一并打开，
> 并让服务端的 `NACOS_USERNAME` / `NACOS_PASSWORD` 指向真实账号——只开服务端认证而不配客户端凭据，
> 表现是所有微服务注册被拒，日志里是 Nacos 403 而不像「网络问题」，很容易查错方向。

### 2. 初始化数据库

**导入顺序以 Base 的 README「2. 初始化数据库」为唯一事实源**（`../../jffast/README.md`，本处不重复列举，
避免两份清单日后漂移）。缺 `sys_post` / `sys_task` / `sys_file` / `flow_sql` 等文件会表现为
「菜单缺失 / Unknown column」，而不是明确报错。

```bash
cd jffast-cloud/docker
set -a; . ./.env; set +a             # 把 .env 导出到当前 shell，别把口令写死在命令行里
: "${MYSQL_DB:=jp_fast}"             # 与 compose 的 ${MYSQL_DB:-jp_fast} 同口径兜底
docker exec -i jffast-mysql mysql -uroot -p"$MYSQL_PASSWORD" "$MYSQL_DB" < ../../jffast/sql/system_sql.sql
# ……其余文件按上述 README 清单顺序，逐条套用同一行形式
```

> Flowable 引擎表（`sql/flowable_schema/`）+ 工作流业务表（`sql/flow_sql.sql`）**必须导入**：
> Flowable 8.0.0 在「完全空库」时会误判版本走升级路径而建表失败（`database-schema-update: true`
> 救不了空库，实测启动即 `FlowableOptimisticLockingException`），详见
> [jffast-cloud-flow 的 application.yml](jffast-cloud-biz/jffast-cloud-flow/src/main/resources/application.yml) 注释。

### 3. 推送 Nacos 共享配置

在 Nacos 控制台新建 `jffast-common.yml`（Group: `DEFAULT_GROUP`），内容参考 [docker/nacos-config/jffast-common.yml](docker/nacos-config/jffast-common.yml)。

### 4. 编译启动 Cloud 服务

```bash
# 编译整个 Cloud 项目
cd jffast-cloud
mvn clean install -DskipTests

# 宿主机跑服务时，连接基础设施的凭据必须与 docker/.env **同一份值**：
# yml 里是 ${REDIS_PASSWORD:} / ${MYSQL_PASSWORD:root} 这类占位，不导出就会拿默认空值
# 去连一个带密码的 Redis —— 表现为网关能起、登录后每个接口 401/500，排查方向容易跑偏。
set -a; . docker/.env; set +a

# 启动 System 服务（先）
cd jffast-cloud-biz/jffast-cloud-system
mvn spring-boot:run

# 启动 Gateway（后）
cd jffast-cloud-gateway
mvn spring-boot:run
```

### 5. 验证

- Gateway 健康：http://localhost:8080/actuator/health
- System 路由：http://localhost:8080/api/sys/actuator/health
- Flow 路由：http://localhost:8080/api/flow/actuator/health
- Nacos 服务列表：http://localhost:8848/nacos（应看到 `jffast-gateway` + `jffast-system-service` + `jffast-flow-service`）

> 路径约定：网关前缀 = 下游路径第一段，`StripPrefix=1` 去掉 `/api` 后直接命中下游控制器
> （`/api/sys/**` → `/sys/**`，`/api/flow/**` → `/flow/**`，`/api/demo/**` → `/demo/**`，`/api/social/**` → `/social/**`）。
> 前端把 `VITE_API_URL` 配成 `/api` 即可；各微服务**不要**设置 `server.servlet.context-path`。

#### 前端如何对接（复用现有前端，**无需新建** cloud 前端工程）

前端**不感知**后端是单体还是微服务，只认 `VITE_API_URL`。因此对接网关只需一份 env，**不改一行前端代码**：

```bash
# 两个前端仓库都已内置 .env.cloud，直接以 cloud 模式启动即可
cd jffast-ui && npm run dev -- --mode cloud        # 开源版（base 页面）
cd jffast-ui-pro && npm run dev -- --mode cloud    # 购买了 Pro 的客户（含 Pro 页面）
```

`.env.cloud` 里只有两件事：后端在哪（`VITE_API_URL=/api` + `VITE_PROXY_TARGET=http://localhost:8080`）。
dev 代理由 `vite.config.ts` 按这两个变量自动生成，等价于：

```ts
'/api':    { target: VITE_PROXY_TARGET, changeOrigin: true, ws: true },               // ws:true 是 WebSocket 必需
'/upload': { target: `${VITE_PROXY_TARGET}${VITE_API_URL}`, changeOrigin: true },     // 后端返回的是 /upload/xxx 绝对路径
```

生产环境在 nginx 做同样的两条转发即可。

> **为什么不需要单独的 cloud 前端工程**：菜单、路由、权限都由后端 `sys_menu` 驱动，前端对部署形态零假设，
> 唯一差异就是这两条代理规则。主流开源项目也是这么做的——`plus-ui` 同时服务 RuoYi-Vue-Plus（单体）与
> RuoYi-Cloud-Plus（微服务），`yudao-ui-admin-vue3` 同时服务 ruoyi-vue-pro（单体）与 yudao-cloud（微服务）。
> 开源用户用 `jffast-ui` + 上面配置；买了 Pro 的客户把同样的配置加到 `jffast-ui-pro`，即得 Pro 页面。

**两条容易漏的代理**：

| 路径 | 漏了会怎样 |
|---|---|
| `/upload` → 网关 `/api/upload/**` | 后端落库并返回的是**无前缀绝对路径** `/upload/2026/xxx.png`，前端按原样渲染。漏了表现为「图片全裂、但接口全正常」，很容易误判成上传接口坏了 |
| `/api`（**必须 `ws: true`**） | 实时通知 WebSocket 握手地址是 `${VITE_API_URL}/ws`。不转发 upgrade 请求则永远连不上，表现为「铃铛永远不推送、且没有任何报错」 |

---

## 🐳 Docker 部署

### 完整编排（含应用）

```bash
cd jffast-cloud/docker
# 应用镜像从 **已存在的 target/*.jar** 构建（Dockerfile 只 COPY，不在镜像里跑 maven），
# 所以先在仓库根执行 mvn clean package -DskipTests，否则构建直接报 COPY 源不存在。
# 环境变量同「快速开始 1」：compose 需要 docker/.env（缺失即 fail-fast）。
docker compose up -d --wait   # 含 Nacos + MySQL + Redis + Gateway + System + Flow + Sentinel
```

`--wait` 会等到各容器的 healthcheck 变 healthy 才返回，比 `ps | grep healthy` 可靠
（后者只要**任意一个**服务 healthy 就误报成功）。

### Dockerfile

| 服务 | Dockerfile |
|------|-----------|
| Gateway | [docker/gateway.Dockerfile](docker/gateway.Dockerfile) |
| System Service | [docker/system-service.Dockerfile](docker/system-service.Dockerfile) |
| Flow Service | [docker/flow-service.Dockerfile](docker/flow-service.Dockerfile) |

### 启用 SkyWalking Agent

```bash
# 1. 下载 agent（首次）
powershell docker/skywalking/download-agent.ps1

# 2. 用合并 compose 启动完整栈（基础设施 + 应用 + SkyWalking）
docker compose -f docker/docker-compose.yml \
               -f docker/docker-compose.skywalking.yml up -d

# 3. 访问 UI：http://localhost:8088/skywalking
```

也可只启动 SkyWalking 后端（应用本地运行）：

```bash
cd docker/skywalking
docker compose up -d   # 仅 OAP + UI + ES
```

详见 [docker/skywalking/README.md](docker/skywalking/README.md)。

---

## ⚙️ Nacos 配置

### 共享配置 `jffast-common.yml`

所有微服务通过 `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP` 引入此配置。
⚠️ 旧的 `spring.cloud.nacos.config.shared-configs` 在 **Spring Cloud 2025.0.0 + SCA 2025.0.0.0** 下**完全不生效**
（发布该 data-id 后重启也不会有任何效果，缺陷 #43 实测），请勿再使用；`optional:` 前缀必须保留，
否则客户未发布该配置时服务会启动失败。内容示例：

```yaml
# 公共日志
logging:
  level:
    cn.jfspeed: info

# 公共 Sa-Token（除 Gateway 外，其他服务从 Header 解析 UserContext）
sa-token:
  is-read-body: false
  is-read-cookie: false

# 公共数据库连接池
spring:
  datasource:
    hikari:
      maximum-pool-size: 50
      minimum-idle: 10
```

### 各服务独立配置

每个服务在 Nacos 上有独立 `data-id`：`{spring.application.name}.yml`。例如 `jffast-system-service.yml`：

```yaml
server:
  port: 7201

spring:
  datasource:
    url: jdbc:mysql://jffast-cloud-mysql:3306/jp_fast?...
    username: root
    password: root
```

---

## 🚦 Sentinel 限流熔断

### 启用

Gateway 与 system-service 已在 `pom.xml` 引入 `spring-cloud-starter-alibaba-sentinel`，配置在 `application.yml` 中：

- **Gateway**：本网关是 **Spring Cloud Gateway MVC**（servlet 栈），官方 `sentinel-spring-cloud-gateway-starter` 的 `gw-flow` 路由级限流**覆盖不到**它（WebMVC 适配器进不了路由链，2026-09-23 缺陷 #25 实测）。改由 `cn.jfspeed.gateway.config.SentinelGatewayFilter`（servlet Filter，先于任何 HandlerMapping）手工 `SphU.entry(requestURI)`，规则仍是普通 `rule-type: flow`，被限流返回 `429` JSON
- **system-service**：`spring-cloud-starter-alibaba-sentinel` 方法级 + URL 级限流，规则分 `flow`（流控）+ `degrade`（熔断）两类，URL 阻塞由 `SentinelConfig` 注册的 `BlockExceptionHandler` 统一返回错误 JSON

> **规则里的 `resource` 怎么取名字（易错点）**：两侧都以**请求路径**为资源名，但**前缀不同**——
> 网关在 StripPrefix 之前计数，写**带 `/api` 的原始路径**（如 `/api/sys/login`）；
> 服务侧收到的是去前缀后的路径（如 `/sys/login`）。资源名写错（含历史上写成 `POST:/auth/login`
> 这种带方法前缀、且路径根本不存在的形态）规则会**静默不生效**，压测时表现为"配了限流却没反应"。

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

规则 JSON 存 Nacos，`group = SENTINEL_GROUP`。示例文件见 [docker/nacos-config/sentinel/](docker/nacos-config/sentinel/)：

| data-id | 规则类型 | 示例 |
|---------|---------|------|
| `jffast-gateway-flow-rules.json` | 网关 URL 级流控（resource 带 `/api` 前缀） | [文件](docker/nacos-config/sentinel/jffast-gateway-flow-rules.json) |
| `jffast-system-service-flow-rules.json` | 服务级流控 | [文件](docker/nacos-config/sentinel/jffast-system-service-flow-rules.json) |
| `jffast-system-service-degrade-rules.json` | 服务级熔断 | [文件](docker/nacos-config/sentinel/jffast-system-service-degrade-rules.json) |

### 网关层 URL 级限流

`SentinelGatewayFilter` 以**进入网关的原始请求路径**为资源（如 `/api/sys/login`）；`/actuator/**` 与 `/error` 通过 `shouldNotFilter` 排除——健康检查被限流会让实例被误判不健康进而被摘除。被限流时返回：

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

URL 级阻塞（如 `/sys/user/page`）由 `cn.jfspeed.system.service.config.SentinelConfig` 统一处理，返回对应 HTTP 状态码（429 流控 / 503 熔断 / 403 授权）的 JSON。

规则 JSON 样例见 `docker/nacos-config/sentinel/`，部署与 Dashboard 接入见 `AGENTS.md` 与 `docker/nacos-config/`。

---

## 🔍 SkyWalking 全链路追踪

### 部署 OAP + UI + ES

```bash
cd jffast-cloud/docker/skywalking
docker compose up -d
```

启动后访问 SkyWalking UI：http://localhost:8088/skywalking

### Agent 注入

服务启动时加 `-javaagent`：

```bash
java -javaagent:/path/to/skywalking-agent.jar \
     -Dskywalking.agent.service_name=jffast-system-service \
     -Dskywalking.collector.backend_service=localhost:11800 \
     -jar jffast-cloud-system.jar
```

### 与现有 Zipkin 的关系

- Base / Pro 单体版默认用 Zipkin（`jffast.web.trace-id.enabled=true`）
- Cloud 版推荐 SkyWalking（功能更强，含拓扑图、依赖分析、JVM 监控）
- 两者不冲突，可并存；建议生产环境只用一个

部署细节见 `docker/skywalking/README.md`。

---

## 📦 模块结构

```
jffast-cloud/
├── pom.xml                          # Cloud 父 POM（聚合同步区内联模块 + 依赖管理）
├── LICENSE                          # Apache 2.0（仅覆盖基础框架）
├── jffast-base/                     # Base 同步区（只读，sync-base.ps1 维护）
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
├── jffast-pro-starters/             # ⚠️ 仅购买 Pro 授权后由交付脚本生成，开源仓不含此目录
└── docker/                          # Docker 部署
    ├── docker-compose.yml           # 基础设施编排
    ├── gateway.Dockerfile
    ├── system-service.Dockerfile
    ├── nacos-config/                # Nacos 初始配置
    └── skywalking/                  # SkyWalking 部署
```

---

## 🛠️ 开发新微服务

参考 `jffast-cloud-demo` 模板：

1. 在 `jffast-cloud-biz/` 下复制 `jffast-cloud-demo/`，重命名为 `jffast-cloud-{业务名}`
2. 包名 `cn.jfspeed.{业务名}`
3. 标准 CRUD 结构：`controller/` `service/` `mapper/` `entity/`
4. Entity 继承 `BaseEntity`，Service 继承 `BaseService`，Controller 继承 `BaseController`
5. 在 `jffast-cloud-biz/pom.xml` 加 module 声明
6. 在 Gateway `application.yml` 加路由规则
7. 启用虚拟线程：`spring.threads.virtual.enabled=true`
8. 配置 Nacos 共享配置：用 `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP` 引入 `jffast-common.yml`（**不要**用 `shared-configs`，SCA 2025 下失效）；同时确认本服务的 `spring.data.redis.database` 与其它服务一致（否则会话不通，表现为"登录 200 但业务接口恒 401"）

---

## 📜 许可证

**基础框架**基于 [Apache License 2.0](LICENSE) 开源，可自由用于商业项目。

**Pro 商业能力**（多租户 / 数据权限 / AI / 页面设计器 / OAuth2 授权服务器 / 企业社交登录 /
短信 / 安全策略等，见上文对照表）为**闭源商业授权**，不在本开源仓内，需另行获取授权。

详细架构设计见工作区内部 `架构设计.md`（私有仓库）。
