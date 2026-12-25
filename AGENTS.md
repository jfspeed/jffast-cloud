# jffast-cloud 项目说明

> 疾风框架 **Spring Cloud 微服务版**。Java 21 + Spring Boot 4.1.1 / Spring Cloud 2025.1.3 / Spring Cloud Alibaba 2025.1.0.0（版本以根 `pom.xml` 为准）。
> 本文件面向在本仓工作的贡献者与 AI 编码工具，只写本仓自身约定。

## 项目概览

- **定位**：微服务部署形态。业务模块以 Maven 依赖形式复用 `jffast-base/` 中的 Base 代码（与上游 [jffast](https://github.com/jfspeed/jffast) 同源），Cloud 仓只维护网关、编排、配置与 Cloud 专属代码。
- **协议**：Apache License 2.0，覆盖本仓整体；第三方组件声明见 `NOTICE`。
- **技术栈**：Java 21、Spring Boot / Spring Cloud / Spring Cloud Alibaba、Sa-Token、Nacos、Sentinel、SkyWalking（可选）、MySQL 8、Redis 7。
- **硬约束**：`jffast-base/` 是 Base 源码的只读快照，**禁止直接修改**（改动应提交到上游 jffast 仓，随版本刷新）；Base 已提供的能力优先复用，不要重写，同名 Bean 重复声明会导致启动失败（Spring Boot 默认禁止 override）。

### 端口约定

| 服务 / 组件 | 端口 | 说明 |
|------|:----:|------|
| jffast-cloud-gateway | 8080 | API 网关（`spring.application.name=jffast-gateway`） |
| jffast-cloud-system | 7201 | 系统管理微服务（`jffast-system-service`） |
| jffast-cloud-demo | 7202 | 示例微服务（`jffast-demo-service`，不随默认 compose 启动） |
| jffast-cloud-flow | 7203 | 工作流微服务（`jffast-flow-service`，`--profile flow`） |
| Nacos | 8848 / 9848（控制台 8849） | 配置 + 发现 |
| MySQL | 3306 | 默认库 `jffast` |
| Redis | 6379 | 缓存 + Sa-Token 会话 |
| Sentinel Dashboard | 8858 | 可选（`--profile observability`） |
| SkyWalking OAP / UI | 11800、12800 / 8088 | 可选（overlay + `--profile observability`） |

## 目录结构

```
jffast-cloud/
├── pom.xml                        # 父 POM（聚合 jffast-base/ 与 Cloud 模块）
├── jffast-base/                   # Base 源码只读快照（随版本发布，勿直接修改）
├── jffast-cloud-common/           # UserContext + Filter + SignatureUtil
├── jffast-cloud-feign/            # Feign 透传 + 错误解码
├── jffast-cloud-gateway/          # 网关（WebMVC + Sa-Token + Sentinel Filter）
├── jffast-cloud-biz/
│   ├── jffast-cloud-system/       # 系统微服务（复用 Base jffast-system）
│   ├── jffast-cloud-demo/         # 示例微服务模板
│   └── jffast-cloud-flow/         # 工作流微服务（Flowable 8）
├── sql/                           # 数据库脚本（与 Base 同源，默认 3 个必选 + 2 个可选）
├── deploy/                        # InitDb.java / gen-rsa.sh / seed-sql.sh / init-env.sh
├── docker/                        # compose、Dockerfile、Nacos 配置样例、SkyWalking
└── docs/                          # quickstart.md
```

## 常用命令

| 目的 | 命令 |
|------|------|
| 编译安装 | `mvn -B clean install -DskipTests` |
| 全量单测 | `mvn -B test` |
| 打包（镜像前置） | `mvn -B clean package -DskipTests` |
| 生成 `docker/.env` | `bash deploy/init-env.sh` |
| 默认栈启动 | `cd docker && docker compose up -d --build --wait` |
| 追加工作流服务 | `docker compose --profile flow up -d --build --wait` |
| 可观测组件 | `docker compose --profile observability up -d`（SkyWalking 另叠加 `-f docker-compose.skywalking.yml`） |
| 本机初始化数据库 | `set -a; . docker/.env; set +a; java deploy/InitDb.java` |
| 公开仓自查 | `python .github/scripts/public-hygiene.py --self-test && python .github/scripts/public-hygiene.py` |

## 后端约定

### 服务分层与身份

- **common**：纯工具 + 过滤器；不自带 TraceId（用 Base `jffast-starter-web` 的，避免同名 Bean）。
- **gateway**：`spring-cloud-starter-gateway-server-webmvc` + 虚拟线程；统一鉴权、路由转发、限流。
- **biz**：业务微服务；跨服务走网关 + Feign（生产不直连业务端口）。
- **服务间身份**：网关注入 `X-User-Id` + `X-User-Sign`（HmacSHA256）；下游 `UserContextFilter` 验签通过才写 `UserContext`；Feign 透传签名与 trace；内部签名密钥 `JFFAST_INTERNAL_SIGN_SECRET` 必填，为空时构造期直接失败。

### 接口与权限边界

- CRUD 路径 = 网关前缀去掉后与 Base 控制器一致（`StripPrefix=1`）；**微服务不设 `server.servlet.context-path`**。
- **非 system 服务写 `@SaCheckPermission` 会全拒**（含超管）：权限链依赖 system 进程内能力，细粒度权限由 system 承载或经网关限权 / 回调 system。
- `InternalCallDetector` SPI + `SignedInternalCallDetector`（共享密钥验签）：内部调用无 Sa-Token 会话、不满足 `@SaCheckPermission`；实现只能依据不可伪造证据。
- 网关白名单写**未去前缀的原始 URI**；`jffast.cloud.auth.extra-excludes` 必须是逗号分隔字符串，不是 YAML 列表。
- 事务在 service；避免事务内远程调用。

### 数据库

- 默认 MySQL 8；多库驱动在应用 pom 显式声明。
- 初始化脚本在 `sql/`：`system_sql.sql` → `flowable_schema/flowable_mysql_all.sql` → `system_init_data.sql`（`demo_all.sql`、`ai_knowledge.sql` 可选）。
- Flow 与 system 同库；Flowable 表必须在首次启动前导入。

### Nacos 约定

- 共享配置 `jffast-common.yml`：必须 `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP`（**不要用** `shared-configs`，本版本不生效）；`optional:` 保留，未发布该配置时服务照常启动。
- `sa-token.token-name` 全服务一致；Redis `database` 全服务一致（否则登录 200 业务恒 401）。
- 各服务独立 `{spring.application.name}.yml`；地址用环境变量。

### Sentinel / SkyWalking

- 规则在 Nacos `SENTINEL_GROUP`：`{spring.application.name}-flow-rules.json` / `-degrade-rules.json`；示例见 `docker/nacos-config/sentinel/`。
- 本栈是 Spring Cloud Gateway **MVC** + 自写 `SentinelGatewayFilter`（`SphU.entry(requestURI)`），官方 `gw-flow` 规则不适用；网关 resource = 带 `/api` 的原始 URI，服务侧 = StripPrefix 之后的路径。
- Sentinel 控制台与 SkyWalking 均为可选（`--profile observability`）；SkyWalking 部署见 `docker/skywalking/README.md`。

## 常见坑与已知限制

1. 同名 Bean → 启动失败。
2. `shared-configs` 静默失效 → 用 `spring.config.import` + `optional:`。
3. `token-name` / Redis `database` 不一致 → 登录后恒 401，网关不打业务日志。
4. 无 Sa-Token 服务：`sa-token-core` 为 provided，能力探测隔离。
5. `mvn package` 不带 `clean` 可能不更新胖包内 starter → 改依赖后 `clean` 打包。
6. 多实例：限流 / `@RateLimit` 进程内；Quartz 需数据库集群锁。
7. compose 需要 `docker/.env`（`deploy/init-env.sh` 生成）；宿主机 `mvn spring-boot:run` 前先 `set -a; . docker/.env; set +a`。
8. Nacos 认证与服务端凭据成对：默认 `NACOS_AUTH_ENABLE=false`；开启时各服务 `NACOS_USERNAME` / `NACOS_PASSWORD` 与服务端一致。
9. 基础设施端口只绑 `127.0.0.1`；对外只发布网关 8080，业务端口仅供本机排障。

## 文档索引

| 主题 | 位置 |
|------|------|
| 使用与部署 | `README.md`、`docs/quickstart.md`、`docker/skywalking/README.md` |
| 网关路由表 | `jffast-cloud-gateway/src/main/resources/application.yml` |
| 鉴权 + 白名单 | `jffast-cloud-gateway/src/main/java/cn/jfspeed/gateway/filter/AuthGlobalFilter.java` |
| 下游验签 | `jffast-cloud-common/src/main/java/cn/jfspeed/cloud/common/filter/UserContextFilter.java` |
| 贡献与安全 | `CONTRIBUTING.md`、`SECURITY.md`、`CODE_OF_CONDUCT.md` |
| 变更记录 | git 历史（本仓不使用 CHANGELOG 文件） |

**网关路由摘要**（详见 gateway `application.yml`）：

| 路由 id | 前缀 | 目标 |
|---------|------|------|
| system-service | `/api/sys/**` | `jffast-system-service` `/sys/**` |
| system-social-service | `/api/social/**` | social 回调 |
| flow-service | `/api/flow/**` | `jffast-flow-service` `/flow/**` |
| demo-service | `/api/demo/**` | `jffast-demo-service` `/demo/**` |
| system-ws-service | `/api/ws/**` | WebSocket |
| doc-system-service | `/doc.html` 等 | 无 StripPrefix（仅非生产放行） |

前端 `VITE_API_URL=/api`。改前缀必须同步**白名单原始 URI** 与限流 resource。