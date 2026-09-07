# jpfast-cloud 项目规则

> 疾风框架 **Spring Cloud 微服务版**，JAVA 21 + Spring Boot 3.5.14 + Spring Cloud 2025.0.0 + Spring Cloud Alibaba 2025.0.0.0。
> 与 Base / Pro 单体版**共享同一套业务代码**（jpfast-demo 的 system），仅切换启动入口即可在单体 ↔ 微服务间无缝切换。
> 本项目为商业授权软件，各分布私有规则见工作区 `.trae/rules/project_rules.md`。

---

## 一、项目概览

### 定位

Spring Cloud 微服务架构。业务模块（`jpfast-system`）通过 Maven 依赖被 cloud-system 复用（零复制），
网关统一鉴权 + 路由转发，服务间用 X-User-Sign 签名头传递可信身份。

### 目录结构

```
jpfast-cloud/
├── pom.xml                          # Cloud 父 POM（module 聚合 + 依赖管理）
├── jpfast-base/                     # Base 同步区（只读，sync-base.ps1 维护）
│   ├── jpfast-bom/ jpfast-common/ jpfast-system/
│   └── jpfast-starter-*/（mybatis/web/security/redis/log/file/excel/social/job）
├── jpfast-cloud-common/             # Cloud 公共模块（UserContext + UserContextFilter + TraceIdFilter + SignatureUtil）
├── jpfast-cloud-feign/              # Feign 客户端 + 请求头透传 + 错误解码
├── jpfast-cloud-gateway/            # API 网关（WebMVC + 虚拟线程 + Sa-Token 鉴权）
├── jpfast-cloud-biz/                # 业务微服务聚合
│   ├── jpfast-cloud-system/         # 系统管理微服务（复用 Base jpfast-system）
│   └── jpfast-cloud-demo/           # 示例微服务模板
└── docker/                          # Docker 部署（compose/Dockerfile/Nacos/SkyWalking）
```

### 端口约定表

| 服务 / 组件 | 端口 | 说明 |
|------|:----:|------|
| jpfast-gateway | 8080 | API 网关 |
| jpfast-system-service | 7201 | 系统管理微服务 |
| jpfast-demo-service | 7202 | 示例微服务模板 |
| Nacos | 8848 / 9848 | 配置中心 + 服务发现 |
| MySQL | 3306 | 业务库（默认 `jp_fast`） |
| Redis | 6379 | 缓存 + Sa-Token 会话 |
| Sentinel Dashboard | 8858 | 限流规则可视化（可选） |
| SkyWalking OAP | 11800 / 12800 | 链路后端 |
| SkyWalking UI | 8088 | 链路可视化（映射到 8088 避开 Gateway 8080） |
| Elasticsearch | 9200 | SkyWalking 存储 |

---

## 二、微服务架构

### 服务清单表

| 服务名（spring.application.name） | 模块 | 端口 | 角色 |
|------|------|:----:|------|
| `jpfast-gateway` | jpfast-cloud-gateway | 8080 | 网关：Sa-Token 鉴权、路由转发、X-User-Id/Sign 注入 |
| `jpfast-system-service` | jpfast-cloud-biz/jpfast-cloud-system | 7201 | 系统管理微服务（复用 Base jpfast-system + starter-file/excel） |
| `jpfast-demo-service` | jpfast-cloud-biz/jpfast-cloud-demo | 7202 | 示例微服务模板（新服务参照复制） |

### 服务分层

- **common**（`jpfast-cloud-common`）：只提供纯工具 + 过滤器，不启动。核心类：
  - `context/UserContext` — 用户上下文（ThreadLocal 持有 userId / userSign）
  - `filter/UserContextFilter` — 下游服务校验 X-User-Id/X-User-Sign，验签通过才写入 UserContext
  - `filter/TraceIdFilter` — X-Trace-Id 链路追踪
  - `util/SignatureUtil` — HmacSHA256 签名工具（纯静态，不依赖 Spring）
- **gateway**（`jpfast-cloud-gateway`）：唯一对外入口，`spring-cloud-starter-gateway-server-webmvc`（WebMVC 而非 WebFlux，全同步编程），启用虚拟线程。
- **biz**（`jpfast-cloud-biz`）：业务微服务，`jpfast-cloud-system` + `jpfast-cloud-demo` 聚合。

### 依赖关系

```
gateway / system / demo ──► jpfast-cloud-common（UserContext + 过滤器 + 签名）
system / demo      ──► jpfast-cloud-feign（服务间调用 Header 透传）
system             ──► jpfast-system（Base 同步区业务代码）
各服务             ──► jpfast-base/*（同步区内联模块）
```

### Nacos 配置中心与 data-id 约定

- **共享配置** `jpfast-common.yml`（Group `DEFAULT_GROUP`）：所有服务经
  `spring.cloud.nacos.config.shared-configs` 引入，含虚拟线程开关、Sa-Token 会话、Jackson 序列化、连接池参数。样例见 `docker/nacos-config/jpfast-common.yml`。
- **各服务独立配置**：`{spring.application.name}.yml`，如 `jpfast-system-service.yml`、`jpfast-gateway.yml`。
- **bootstrap.yml** 仅声明 application.name + Nacos config 地址（server-addr=`${NACOS_ADDR:127.0.0.1:8848}`、namespace=`${NACOS_NAMESPACE:}`、file-extension=`yml`），统一走 `spring-cloud-starter-bootstrap`。
- Nacos 地址/命名空间均用环境变量注入，docker 内为 `nacos:8848`。

### Sentinel 限流熔断

- 网关 + system-service/demo 均引入 `spring-cloud-starter-alibaba-sentinel`，`eager: true` 提前加载。
- 规则存 Nacos：`group = SENTINEL_GROUP`，`data-id = {spring.application.name}-{flow|degrade}-rules.json`。
- 网关用 `{app}-gw-flow-rules.json`（路由级 resource 为路由 id）；服务用 `flow`（流控）+`degrade`（熔断），方法级用 `@SentinelResource(value=..., blockHandler=...)`。
- URL 级阻塞由各端 `SentinelConfig` 注册的 `BlockExceptionHandler` 统一返回 JSON（429 流控 / 503 熔断 / 403 授权）。
- 规则 JSON 样例见 `docker/nacos-config/sentinel/`。

### SkyWalking 开关

- Cloud 版推荐 SkyWalking 全链路（对比 Base/Pro 单体默认 Zipkin，二者可并存但生产只用一个）。
- 宿主 agent 注入：`-javaagent:.../skywalking-agent.jar -Dskywalking.agent.service_name=jpfast-xxx-service -Dskywalking.collector.backend_service=localhost:11800`。
- Docker 方式：`docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml up -d`，
  通过 `SW_AGENT_NAME` / `SW_AGENT_COLLECTOR_BACKEND_SERVICES` / `JAVA_TOOL_OPTIONS` 注入（详见该文件）。

---

## 三、微服务开发规范

### 父 POM 指向 base

- Cloud 父 POM `io.github.jpfast:jpfast-cloud:1.0.0-SNAPSHOT`，**不直接继承 base**，而是通过 `<module>` 聚合同步区内联模块 + `dependencyManagement`（import `spring-boot-dependencies` / `spring-cloud-dependencies` / `spring-cloud-alibaba-dependencies` / base `jpfast-bom`）。
- 各业务服务依赖同步区内联模块（`jpfast-system`、`jpfast-starter-*`）时无需写版本号，由依赖管理统一。
- 编译前须先 build Base 版（`cd jpfast && mvn clean install -DskipTests`），Cloud 依赖 base 的 local 产物。

### 同步区 jpfast-base（只读）

- `jpfast-base/` 是 Base 代码内联同步区，**只读**，禁止直接修改。
- 修改 base 逻辑须改 `jpfast/` 下源码，再运行 `pwsh _infra/scripts/sync/sync-base.ps1`（含 `-Target jpfast-cloud`），提交前跑 `-Mode verify` 确认无漂移。
- 业务服务引用同步区模块时依赖 Base 的 local install 产物 + Nacos 配置，二者一致才能正常启动。

### X-User-Sign 网关验签规范（核心安全约定）

网关与下游微服务共享密钥签名，防止绕过网关直连微服务端口伪造用户身份：

1. **配置前缀**：`jpfast.cloud.internal.sign-secret`，默认 `jpfast-cloud-dev-internal-secret`；
   生产必须用环境变量 `JPFAST_INTERNAL_SIGN_SECRET` 覆盖为强随机值（**网关与所有服务必须一致**）。
2. **网关（AuthGlobalFilter）**：Sa-Token 校验通过后，签发
   `X-User-Id`（loginId）+ `X-User-Sign`（`SignatureUtil.sign(secret, userId)`，HmacSHA256 十六进制小写）两个请求头注入下游。
3. **下游（UserContextFilter）**：用共享密钥验签（`SignatureUtil.verify`），验签通过才将 userId 写入 `UserContext`（ThreadLocal）；验签失败/非法 ID 按**匿名**处理，不阻断请求但无用户上下文。
4. **服务间调用（Feign）**：`FeignUserContextInterceptor` 自动透传 `X-User-Id` / `X-User-Sign` / `X-Trace-Id`，保证链路身份与追踪连续。
5. **约定**：新增微服务必须依赖 `jpfast-cloud-common` 获得 UserContextFilter/SignatureUtil，且配置一致的 sign-secret，否则验签失败、无法识别登录用户。

### 生产 fail-fast 与白名单收敛

- **网关白名单分级**（`AuthGlobalFilter`）：
  - 任何环境放行：`/auth/login`、`/auth/captcha`、`/auth/register`。
  - 仅开发/测试环境放行：`/doc.html`、`/webjars/**`、`/v3/api-docs/**`、`/actuator/**`。
  - **生产环境（active profile = prod 或 production）这些文档/监控端点一律要求鉴权**，收敛对外暴露面。
- 生产环境安全感：`sign-secret` 用 `JPFAST_INTERNAL_SIGN_SECRET` 覆盖；数据库/Redis/Nacos 口令一律走环境变量（`MYSQL_PASSWORD` / `REDIS_PASSWORD` / Nacos 开启 `NACOS_AUTH_ENABLE`）。
- 新服务上线生产前排查是否有 endpoint 落入白名单或因注解/配置泄露内部信息。

### jpfast.cloud.* 配置前缀

| 配置项 | 说明 | 环境变量覆盖 |
|------|------|------|
| `jpfast.cloud.internal.sign-secret` | 网关/服务间内部签名密钥 | `JPFAST_INTERNAL_SIGN_SECRET` |
| `jpfast.web.enabled` / `mybatis` / `security` / `log` | Base Starter 开关（服务需显式开启） | - |

---

## 四、数据库规范

- **多数据库 MyBatis-Plus 原生支持**：`jpfast-starter-mybatis` 的驱动依赖为 `optional`，由**应用层显式声明**驱动。切库只改各服务 `pom.xml` 驱动坐标 + `application.yml` 数据源即可（MySQL → PostgreSQL / Oracle / DM / Kingbase），详见文档站 `/guide/multi-database.md`。
- 默认 MySQL 8.0（`com.mysql:mysql-connector-j`，runtime），连接串均支持 `${MYSQL_HOST}`/`${MYSQL_PORT}`/`${MYSQL_DB}` 环境变量注入，只读库名默认 `jp_fast`。
- 连接池统一 Hikari：`maximum-pool-size: 50`、`minimum-idle: 10`（可在 Nacos 共享或各服务 yml 覆盖）。
- `mybatis-plus.mapper-locations: classpath*:mapper/**/*.xml`。
- 业务库初始化脚本复用 Base：`jpfast/sql/system_sql.sql` + `jpfast/sql/system_init_data.sql`（用 docker exec 灌入 `jp_fast`）。

---

## 五、关键文件速查

- **网关路由配置**：`jpfast-cloud-gateway/src/main/resources/application.yml`（routes：`system-service`→`lb://jpfast-system-service` Path `/api/system/**`、`auth-service` 同 target Path `/api/auth/**`，均 `StripPrefix=1`）。
- **网关鉴权**：`jpfast-cloud-gateway/.../filter/AuthGlobalFilter.java`；Sentinel：`.../config/SentinelConfig.java`；异常响应：`.../handler/GatewayExceptionHandler.java`。
- **服务校验**：`jpfast-cloud-common/.../filter/UserContextFilter.java` + `SignatureUtil.java`；服务间：`jpfast-cloud-feign/.../interceptor/FeignUserContextInterceptor.java`。
- **各服务 bootstrap**：`jpfast-cloud-gateway`、`jpfast-cloud-biz/jpfast-cloud-system`、`jpfast-cloud-biz/jpfast-cloud-demo` 的 `src/main/resources/bootstrap.yml`（统一 Nacos 配置）。
- **Docker 部署**：
  - `docker/docker-compose.yml` — Nacos(v3.0.3)+MySQL8.0+Redis7+Gateway+System 一键编排。
  - `docker/gateway.Dockerfile`、`docker/system-service.Dockerfile` — 应用镜像。
  - `docker/nacos-config/` — 共享配置 + Sentinel 规则 JSON 初始样例。
  - `docker/skywalking/`（README + docker-compose.yml + download-agent.ps1）与 `docker/docker-compose.skywalking.yml` — SkyWalking（ES8.11.1 + OAP9.4.0 + UI9.4.0）。
- **CI**：`.github/workflows/ci.yml`。
- **治理元文档**（私有规划）：`_infra/docs/`；编码规范公开副本：`jpfast/docs/开发规范.md`、`jpfast/docs/前端开发指南.md`。