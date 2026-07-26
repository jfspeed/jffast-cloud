<div align="center">

# 🌪️ 疾风 (jpfast) Cloud

> 极速开发，如风而至 —— Spring Cloud 微服务版，零业务代码修改切换部署模式

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.14-brightgreen)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.0.0-blue)](https://spring.io/projects/spring-cloud)
[![Spring Cloud Alibaba](https://img.shields.io/badge/Spring%20Cloud%20Alibaba-2025.0.0.0-orange)](https://sca.aliyun.com/)
[![JDK](https://img.shields.io/badge/JDK-21-orange)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-商业授权-red)]()

[快速开始](#快速开始) · [架构](#架构) · [服务清单](#服务清单) · [Docker 部署](#docker-部署) · [Nacos 配置](#nacos-配置)

</div>

---

## 🌟 项目简介

疾风 Cloud 是疾风框架的**微服务版**，与 Base / Pro 单体版**共享同一套业务代码**，仅切换启动入口即可在单体 ↔ 微服务之间无缝切换。

### 核心特性

| 特性 | 说明 |
|------|------|
| 🔄 **零代码切换** | 业务模块（jpfast-system）以 Maven 依赖形式被 cloud-system 复用，单体改一行 Cloud 受益 |
| ⚡ **虚拟线程** | 所有服务启用 `spring.threads.virtual.enabled=true`，JDK 21 原生协程 |
| 🛡️ **WebMVC Gateway** | 用 `spring-cloud-starter-gateway-server-webmvc` 而非 WebFlux，全同步编程模型，调试简单 |
| 🔐 **Sa-Token 鉴权** | 网关统一鉴权，通过 `X-User-Id` Header 传 UserContext，下游 `UserContextFilter` 解析到 ThreadLocal |
| 📡 **Nacos 配置中心** | 共享配置 `jpfast-common.yml` + 各服务独立配置，热更新 |
| 🚦 **Sentinel 限流熔断** | 网关 + 服务双层限流，规则存 Nacos 动态推送 |
| 🔍 **SkyWalking 全链路** | agent 注入式，OAP + UI + ES 一键 docker-compose 部署 |
| 📦 **Docker 一键启动** | `docker compose up -d` 含 Nacos + MySQL + Redis + Gateway + System |

### 与 Base / Pro 的关系

| 维度 | Base（单体） | Pro（单体增强） | Cloud（微服务） |
|------|:----------:|:--------------:|:--------------:|
| 启动入口 | `jpfast-boot` | `jpfast-pro-boot` | `jpfast-cloud-gateway` + `jpfast-cloud-system` |
| 业务代码 | `jpfast-system` | `jpfast-system` + Pro 增强 | 复用 Base `jpfast-system`（零重复） |
| 配置中心 | application.yml | application.yml | Nacos |
| 服务发现 | - | - | Nacos Discovery |
| 网关 | - | - | Spring Cloud Gateway WebMVC |
| 多租户 | Starter 按需 | Starter 按需 | 同 Pro |
| 部署 | 单进程 | 单进程 | 多进程 + K8s 推荐 |

---

## 🏗️ 架构

```
                              ┌─────────────────────┐
                              │   Nacos Config &    │
                              │   Discovery (8848)  │
                              └──────────┬──────────┘
                                         │
       客户端 ──── HTTP ────► ┌──────────▼──────────┐
                              │  jpfast-cloud-      │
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
| **Gateway** | `jpfast-cloud-gateway` | 8080 | API 网关，Sa-Token 鉴权 + 路由转发 |
| **System Service** | `jpfast-cloud-biz/jpfast-cloud-system` | 7201 | 系统管理微服务（复用 Base jpfast-system） |
| **Demo Service** | `jpfast-cloud-biz/jpfast-cloud-demo` | 7202 | 示例微服务模板 |
| **Cloud Common** | `jpfast-cloud-common` | - | 公共模块（UserContext + UserContextFilter） |
| **Cloud Feign** | `jpfast-cloud-feign` | - | Feign 客户端 + 请求头透传 |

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
- 已编译 Base 版（`cd jpfast && mvn clean install -DskipTests`）

### 1. Docker 一键启动基础设施

```bash
cd jpfast-cloud/docker
docker compose up -d   # 启动 Nacos + MySQL + Redis
```

等待约 30 秒，确认 Nacos 控制台（http://localhost:8848/nacos，默认 nacos/nacos）能访问。

### 2. 初始化数据库

```bash
docker exec -i jpfast-mysql mysql -uroot -proot jp_fast < ../../jpfast/sql/system_sql.sql
docker exec -i jpfast-mysql mysql -uroot -proot jp_fast < ../../jpfast/sql/system_init_data.sql
```

### 3. 推送 Nacos 共享配置

在 Nacos 控制台新建 `jpfast-common.yml`（Group: `DEFAULT_GROUP`），内容参考 [docker/nacos-config/jpfast-common.yml](docker/nacos-config/jpfast-common.yml)。

### 4. 编译启动 Cloud 服务

```bash
# 编译整个 Cloud 项目
cd jpfast-cloud
mvn clean install -DskipTests

# 启动 System 服务（先）
cd jpfast-cloud-biz/jpfast-cloud-system
mvn spring-boot:run

# 启动 Gateway（后）
cd jpfast-cloud-gateway
mvn spring-boot:run
```

### 5. 验证

- Gateway 健康：http://localhost:8080/actuator/health
- System 路由：http://localhost:8080/api/system/actuator/health
- Nacos 服务列表：http://localhost:8848/nacos（应看到 `jpfast-gateway` + `jpfast-system-service`）

---

## 🐳 Docker 部署

### 完整编排（含应用）

```bash
cd jpfast-cloud/docker
docker compose up -d   # 含 Nacos + MySQL + Redis + Gateway + System
```

详见 [docker/docker-compose.yml](docker/docker-compose.yml)。

### Dockerfile

| 服务 | Dockerfile |
|------|-----------|
| Gateway | [docker/gateway.Dockerfile](docker/gateway.Dockerfile) |
| System Service | [docker/system-service.Dockerfile](docker/system-service.Dockerfile) |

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

### 共享配置 `jpfast-common.yml`

所有微服务通过 `spring.cloud.nacos.config.shared-configs` 引入此配置。内容示例：

```yaml
# 公共日志
logging:
  level:
    io.github.jpfast: info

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

每个服务在 Nacos 上有独立 `data-id`：`{spring.application.name}.yml`。例如 `jpfast-system-service.yml`：

```yaml
server:
  port: 7201

spring:
  datasource:
    url: jdbc:mysql://jpfast-cloud-mysql:3306/jp_fast?...
    username: root
    password: root
```

---

## 🚦 Sentinel 限流熔断

### 启用

Gateway 与 system-service 已在 `pom.xml` 引入 `spring-cloud-starter-alibaba-sentinel`，配置在 `application.yml` 中：

- **Gateway**：`sentinel-spring-cloud-gateway-starter` 路由级限流，规则 `rule-type: gw-flow`，回退返回 `429` JSON
- **system-service**：`spring-cloud-starter-alibaba-sentinel` 方法级 + URL 级限流，规则分 `flow`（流控）+ `degrade`（熔断）两类，URL 阻塞由 `SentinelConfig` 注册的 `BlockExceptionHandler` 统一返回错误 JSON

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
| `jpfast-gateway-gw-flow-rules.json` | 网关路由级流控 | [文件](docker/nacos-config/sentinel/jpfast-gateway-gw-flow-rules.json) |
| `jpfast-system-service-flow-rules.json` | 服务级流控 | [文件](docker/nacos-config/sentinel/jpfast-system-service-flow-rules.json) |
| `jpfast-system-service-degrade-rules.json` | 服务级熔断 | [文件](docker/nacos-config/sentinel/jpfast-system-service-degrade-rules.json) |

### 网关层路由级限流

Gateway 自动对所有路由启用 Sentinel 限流。`resource` 为路由 `id`（如 `system-service`、`auth-service`），被限流时返回：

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

URL 级阻塞（如 `/sys/user/page`）由 `io.github.jpfast.system.service.config.SentinelConfig` 统一处理，返回对应 HTTP 状态码（429 流控 / 503 熔断 / 403 授权）的 JSON。

详见 [文档站 Sentinel 指南](https://jpfast.cc/pro/cloud/sentinel)。

---

## 🔍 SkyWalking 全链路追踪

### 部署 OAP + UI + ES

```bash
cd jpfast-cloud/docker/skywalking
docker compose up -d
```

启动后访问 SkyWalking UI：http://localhost:8088/skywalking

### Agent 注入

服务启动时加 `-javaagent`：

```bash
java -javaagent:/path/to/skywalking-agent.jar \
     -Dskywalking.agent.service_name=jpfast-system-service \
     -Dskywalking.collector.backend_service=localhost:11800 \
     -jar jpfast-cloud-system.jar
```

### 与现有 Zipkin 的关系

- Base / Pro 单体版默认用 Zipkin（`jpfast.web.trace-id.enabled=true`）
- Cloud 版推荐 SkyWalking（功能更强，含拓扑图、依赖分析、JVM 监控）
- 两者不冲突，可并存；建议生产环境只用一个

详见 [文档站 SkyWalking 指南](https://jpfast.cc/pro/cloud/skywalking)。

---

## 📦 模块结构

```
jpfast-cloud/
├── pom.xml                          # Cloud 父 POM（parent 指向 Base jpfast）
├── jpfast-base/                     # Base 同步区（只读，sync-base.ps1 维护）
│   ├── jpfast-bom/
│   ├── jpfast-common/
│   ├── jpfast-system/
│   └── jpfast-starter-*/
├── jpfast-cloud-common/             # Cloud 公共（UserContext + UserContextFilter）
├── jpfast-cloud-feign/              # Feign 客户端 + Header 透传
├── jpfast-cloud-gateway/            # API 网关（WebMVC + 虚拟线程）
├── jpfast-cloud-biz/                # Cloud 业务服务聚合
│   ├── jpfast-cloud-system/         # 系统管理微服务（复用 Base jpfast-system）
│   └── jpfast-cloud-demo/           # 示例微服务模板
└── docker/                          # Docker 部署
    ├── docker-compose.yml           # 基础设施编排
    ├── gateway.Dockerfile
    ├── system-service.Dockerfile
    ├── nacos-config/                # Nacos 初始配置
    └── skywalking/                  # SkyWalking 部署
```

---

## 🛠️ 开发新微服务

参考 `jpfast-cloud-demo` 模板：

1. 在 `jpfast-cloud-biz/` 下复制 `jpfast-cloud-demo/`，重命名为 `jpfast-cloud-{业务名}`
2. 包名 `io.github.jpfast.{业务名}`
3. 标准 CRUD 结构：`controller/` `service/` `mapper/` `entity/`
4. Entity 继承 `BaseEntity`，Service 继承 `BaseService`，Controller 继承 `BaseController`
5. 在 `jpfast-cloud-biz/pom.xml` 加 module 声明
6. 在 Gateway `application.yml` 加路由规则
7. 启用虚拟线程：`spring.threads.virtual.enabled=true`
8. 配置 Nacos 共享配置：`spring.cloud.nacos.config.shared-configs` 引入 `jpfast-common.yml`

---

## 📜 许可证

本项目为**商业授权**软件，未经授权不得用于商业用途。

详细架构设计请参阅 [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md)
