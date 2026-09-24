# jpfast-cloud 项目规则

> 疾风框架 **Spring Cloud 微服务版**，JAVA 21 + Spring Boot 3.5.14 + Spring Cloud 2025.0.0 + Spring Cloud Alibaba 2025.0.0.0。
> 与 Base / Pro 单体版**共享同一套业务代码**（jpfast-demo 的 system），仅切换启动入口即可在单体 ↔ 微服务间无缝切换。
> **复用优先（硬约束）**：动手写工具类 / 注解 / 过滤器 / 公共模块前，先查 Base `jpfast/docs/开发规范.md` §18 与 Base `jpfast/AGENTS.md` 可复用能力索引；**Base 已提供的能力禁止重写**（同名 Bean 冲突已多次踩坑），缺口才允许在 `jpfast-cloud-common` 自建。改 Base 逻辑一律改 `jpfast/` 后跑 `sync-base.ps1`，**禁止直接改 `jpfast-base/` 同步区**。
> **开源边界（重要）**：本仓库对外开源的是**基础框架骨架**（Apache 2.0），**不含** Pro 商业能力
> （多租户 / 数据权限 / AI / 页面设计器 / OAuth2 授权服务器 / 企微钉钉 / 短信 / 安全策略）。
> 商业能力在客户购买授权后交付到 `jpfast-pro-starters/` 目录，
> 该目录**只应存在于客户私有仓库**，禁止推送进公开分支。各分布私有规则见工作区 `.trae/rules/project_rules.md`。
> **最后更新：2026-09-24**
>
> **商业能力如何获取**：上表右侧的能力需**另行获取商业授权**（对比与获取方式见文档站 / 联系作者）。
> 授权后的落地由授权方执行，**本仓库侧无需手工改动任何文件**；交付完成后会附带一份
> `PRO-DELIVERY.md` 作业指导书，列明该次交付包含的模块、配置落点、建表脚本与冒烟验证清单。
>
> **交付后约定**：随授权交付进来的商业能力目录视为**第三方依赖，请勿修改**（需要调整请走定制单），
> 业务改动请放在 `jpfast-cloud-biz/` 下自己的服务里——这样后续补丁才能干净应用，
> 否则每次升级都会退化成需要人工合并的冲突。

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
├── jpfast-cloud-common/             # Cloud 公共模块（UserContext + UserContextFilter + SignatureUtil）
├── jpfast-cloud-feign/              # Feign 客户端 + 请求头透传 + 错误解码
├── jpfast-cloud-gateway/            # API 网关（WebMVC + 虚拟线程 + Sa-Token 鉴权）
├── jpfast-cloud-biz/                # 业务微服务聚合
│   ├── jpfast-cloud-system/         # 系统管理微服务（复用 Base jpfast-system）
│   ├── jpfast-cloud-demo/           # 示例微服务模板
│   └── jpfast-cloud-flow/           # 工作流微服务（Flowable 7 + 流程通知）
└── docker/                          # Docker 部署（compose/Dockerfile/Nacos/SkyWalking）
```

### 端口约定表

| 服务 / 组件 | 端口 | 说明 |
|------|:----:|------|
| jpfast-gateway | 8080 | API 网关 |
| jpfast-system-service | 7201 | 系统管理微服务 |
| jpfast-demo-service | 7202 | 示例微服务模板 |
| jpfast-flow-service | 7203 | 工作流微服务（Flowable 7 引擎 + 流程通知） |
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
| `jpfast-flow-service` | jpfast-cloud-biz/jpfast-cloud-flow | 7203 | 工作流微服务（复用内联 `jpfast-flow` + Flowable 引擎；**独立成服务而非并入 system**，使改 BPMN/升级引擎不必重启 system 中断全站登录） |

### 工作流服务约定

- 网关路由：`/api/flow/**` → `lb://jpfast-flow-service`，`StripPrefix=1`。
  下游 `jpfast-flow` 的控制器路径本身就是 `/flow/process`、`/flow/task` 等，因此去掉 `/api` 后正好命中，**不要给该服务设 context-path**。
- 与 system 服务**共用同一个库**：Flowable 引擎表（`ACT_*`/`FLW_*`）必须与业务数据同库同事务。
- 建表复用 base 脚本，按序执行：`jpfast-base/…/sql` 不可用时直接用 base 仓库的
  `jpfast/sql/flowable_schema/flowable_mysql_all.sql`（引擎表；**Flowable 7.1.0 空库自动建表会失败，必须手工导入**）
  → `jpfast/sql/system_sql.sql` → `jpfast/sql/system_init_data.sql` → `jpfast/sql/flow_sql.sql`（`wf_category` + 工作流菜单 **3000–3043**；
  该菜单段连撞两次：原 1500–1599 撞 system 菜单 1005 的按钮 1501-1504（多行 INSERT 整体失败，工作流入口全丢），
  改 2000–2043 又撞菜单 1011（在线用户）的按钮 2001/2002（`INSERT IGNORE` 静默丢掉「流程分类/流程定义」→ 前端路由缺失 → 空白页）。
  2026-09-22 空库复核 + 前端 E2E 后迁至 3000 段；**分配新段前先查 `sys_menu` 实际占用**）。
- 鉴权：网关签发 token → 下游 Sa-Token 经 **Redis 共享会话**读出登录用户（`LoginUtil`/`StpUtil` 可用），
  因此本服务必须配 Redis 且与 system 同一 Redis 实例。

### 服务分层

- **common**（`jpfast-cloud-common`）：只提供纯工具 + 过滤器，不启动。核心类：
  - `context/UserContext` — 用户上下文（ThreadLocal 持有 userId / userSign）
  - `filter/UserContextFilter` — 下游服务校验 X-User-Id/X-User-Sign，验签通过才写入 UserContext
  - **刻意不再自带 TraceId 过滤器**：base 的 `jpfast-starter-web`（`JpFastWebAutoConfiguration`）
    已提供 bean 名同为 `traceIdFilter` 的实现，且更完整（额外写 `spanId`、复用 Micrometer Tracing
    的 traceId/spanId、ULID 兜底、`OncePerRequestFilter`）。本模块原先那份是重名简化版，
    两者同在 classpath 上会因 `allow-bean-definition-overriding=false`（Boot 默认）抛
    `BeanDefinitionOverrideException` 导致**应用完全起不来**，故已删除（2026-09-20 端到端验收实测）。
    链路追踪由 base 那条接管，开关仍是 `jpfast.web.trace-id.enabled`（默认 true）。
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
  `spring.config.import: optional:nacos:jpfast-common.yml?group=DEFAULT_GROUP` 引入，含虚拟线程开关、Sa-Token 会话、Jackson 序列化、连接池参数。样例见 `docker/nacos-config/jpfast-common.yml`。
- ⚠️ **不要用 `spring.cloud.nacos.config.shared-configs`**：本项目是 Spring Cloud 2025.0.0 + SCA 2025.0.0.0，
  该旧写法**完全不生效**（2026-09-23 实测：发布该 data-id 后重启，只存在于该配置的探针键在 `/actuator/env` 里
  404、Nacos 客户端日志里连该 dataId 的请求都没有；把它挪进 `bootstrap.yml` 同样无效，
  `spring-cloud-starter-bootstrap` 在本版本已是摆设）。改用 `spring.config.import` 后立刻生效，
  且 **Nacos 优先级高于本地 `application.yml`**（实测 `sa-token.timeout` 由 86400 被 Nacos 的 12345 覆盖）。
  `optional:` 前缀**必须**加，否则客户未发布该配置时服务直接启动失败。
- ⚠️ **`sa-token.token-name` 是不变式，必须全服务一致**（含网关）：它既是前端携带 token 的请求头名，
  **又是 Sa-Token 在 Redis 里拼接 key 的前缀**。不一致会导致「登录成功但所有业务接口恒 401」——
  网关查 `token:login:token:xxx`，而签发方写的是 `satoken:login:token:xxx`，会话永不互通。
  取值统一为 `token`（与 base 的 `jpfast-boot/application.yml` 对齐），
  且**各服务 `application.yml` 里显式写了一份**，不单纯依赖共享配置下发（该 data-id 缺失时不能静默降级成默认值 `satoken`）。
- ⚠️ **Redis 会话库也是不变式：`database` 必须全服务一致**（本套统一 `database: ${REDIS_DATABASE:3}`）。
  会话要求「同一个 Redis 实例 + 同一个 `database` + 同一个 `token-name`」三者同时一致 ——
  少任何一条的症状都是**登录 200、之后所有业务接口恒 401**，而且**网关侧不打日志**
  （`AuthGlobalFilter` 只在异常分支打 500），前端与网关日志里都看不到痕迹。
  2026-09-23 实测（缺陷 #44）：网关落在 db0、system 落在 db3 → 门禁从 27/0/3 掉到 11/15/4；
  取证靠 `redis-cli -n <db> KEYS '*login:token*'`（新 token 只在 db3）+ `/actuator/env/spring.data.redis.database`。
  新增服务时**别忘**在它的 `spring.data.redis` 下写这一行（AI 脚手架模板原来就漏了，已补）。
  2026-09-21 实测踩坑，详见根 `AGENTS.md` 机制三「第二轮运行时验收」。
- **各服务独立配置**：`{spring.application.name}.yml`，如 `jpfast-system-service.yml`、`jpfast-gateway.yml`。
- **bootstrap.yml** 仅声明 application.name + Nacos config 地址（server-addr=`${NACOS_ADDR:127.0.0.1:8848}`、namespace=`${NACOS_NAMESPACE:}`、file-extension=`yml`），统一走 `spring-cloud-starter-bootstrap`。
- Nacos 地址/命名空间均用环境变量注入，docker 内为 `nacos:8848`。

### ⚠️ 服务间调用与权限：两个必须知道的边界（缺陷 #36 / #45，2026-09-23 实测）

**1）非 system 服务里写 `@SaCheckPermission` 是无效的（会**全拒**，连超管也拒）。**
权限判定链是 `SaTokenStpInterfaceImpl` → `LoginUtil.getPermList()` / `getRoleCodeList()`：
前者对超管要 `Class.forName("io.github.jpfast.system.service.SysMenuService")` + `SpringUtil.getBean`
（**进程内**遍历 `sys_menu` 的 F 类菜单），后者要反序列化会话里的 `SysUser`（反射调 `SysUser.getRoleList()`）。
而 cloud 的非 system 服务（demo / ai）**按设计不带 `jpfast-system`**（见 demo 的 pom：
"不鉴权的业务服务（鉴权在网关做完）"）⇒ 两者都拿不到 ⇒ 权限与角色列表都为空 ⇒
`@SaCheckPermission`（**含 `orRole = super_admin` 兜底**）对所有人一律拒绝。
需要细粒度权限时：走**网关按路径限权**、或把 `jpfast-system` 加到该服务（分库部署不可行）、或 Feign 回调 system 校验。

**2）服务间调用（Feign）已能与"需登录"接口互通（#45 已修，采用"不扩散用户凭据"的方案）。**
`SaTokenConfig` 在 `StpUtil.checkLogin()` 之前会咨询 SPI `io.github.jpfast.security.config.InternalCallDetector`；
cloud 侧由 `jpfast-cloud-common` 的 `SignedInternalCallDetector` 实现 —— 判定依据是
`UserContext.getUserId() != null`，而该值**只在 `UserContextFilter` 用共享密钥验签通过后**才被写入
（裸造 `X-User-Id` 无效，2026-09-23 实测：伪造 `999999` 落库仍是 `createBy=1`）。
⇒ 经网关代理、或由服务经 Feign 透传（签名原样复制、下游再验签）的调用，不再被登录校验拦住；
单体**没有**该实现 bean，行为与改动前完全一致。
⚠️ 两条能力边界：① 内部调用期间**没有 Sa-Token 会话** —— `LoginUtil` 那套（会话里的 `SysUser`、
`getLoginUserId()` 等）取不到用户，需要身份请读 `UserContext.getUserId()`；
② 内部调用**仍不满足** `@SaCheckPermission`（权限来自会话/菜单，见上面第 1 条）。
若某个服务要自己实现 `InternalCallDetector`，**只允许**依据不可伪造的证据（共享密钥签名）判断，
否则等于对所有人开放越权。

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
  - 任何环境放行：`/api/sys/login`、`/api/sys/getCode`、`/api/sys/needCaptcha`、`/api/sys/phoneLogin`、
    `/api/sys/sendPhoneCode`、`/api/social/authorize`、`/api/social/callback`、`/api/upload/**`、`/api/ws/**`。
  - 仅开发/测试环境放行：`/doc.html`、`/webjars/**`、`/v3/api-docs/**`、`/actuator/**`。
  - **生产环境（active profile = prod 或 production）这些文档/监控端点一律要求鉴权**，收敛对外暴露面。
  - 白名单写的是**未去前缀的原始 URI**（servlet Filter 先于 StripPrefix 执行）；**改路由前缀必须同步改这里**。
  - `/api/upload/**` 与 base 的 `SaTokenConfig.AUTH_WHITELIST` 中 `/upload/**` 保持一致（头像需在登录页可见）。
    要收紧为「必须登录才能看上传文件」，删掉该项并让前端带 token 取图。
- 生产环境安全感：`sign-secret` 用 `JPFAST_INTERNAL_SIGN_SECRET` 覆盖；数据库/Redis/Nacos 口令一律走环境变量（`MYSQL_PASSWORD` / `REDIS_PASSWORD` / Nacos 开启 `NACOS_AUTH_ENABLE`）。
- 新服务上线生产前排查是否有 endpoint 落入白名单或因注解/配置泄露内部信息。

### jpfast.cloud.* 配置前缀

| 配置项 | 说明 | 环境变量覆盖 |
|------|------|------|
| `jpfast.cloud.internal.sign-secret` | 网关/服务间内部签名密钥 | `JPFAST_INTERNAL_SIGN_SECRET` |
| `jpfast.cloud.auth.extra-excludes` | 网关**额外放行路径**（逗号分隔，Ant 风格，**未去前缀的原始 URI**，任何环境都生效含生产）。让「放行哪些前缀」变成配置而非改 `AuthGlobalFilter` 源码——改源码会让框架升级必然产生 git 冲突 | - |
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

- **网关路由配置**：`jpfast-cloud-gateway/src/main/resources/application.yml`。**路径约定 = 网关前缀即下游路径的第一段**，`StripPrefix=1` 去掉 `/api` 后直接命中下游控制器，因此各微服务**不设** `server.servlet.context-path`：

  | 路由 id | 前缀 | 下游 | 目标 |
  |---|---|---|---|
  | `system-service` | `/api/sys/**` | `lb://jpfast-system-service` | `/sys/**`（base 控制器） |
  | `system-social-service` | `/api/social/**` | `lb://jpfast-system-service` | `/social/**`（base 社交登录回调，不在 `/sys` 下） |
  | `flow-service` | `/api/flow/**` | `lb://jpfast-flow-service` | `/flow/**`（jpfast-flow 控制器） |
  | `demo-service` | `/api/demo/**` | `lb://jpfast-demo-service` | `/demo/**`（示例服务） |
  | `system-upload-service` | `/api/upload/**` | `lb://jpfast-system-service` | `/upload/**`（上传文件静态资源，`WebMvcConfig` 映射） |
  | `system-ws-service` | `/api/ws/**` | `lb://jpfast-system-service` | `/ws/**`（站内通知 WebSocket） |
  | `doc-system-service` | `/doc.html`、`/webjars/**`、`/v3/api-docs/**` | `lb://jpfast-system-service` | 同路径（**无 StripPrefix**） |

  前端把 `VITE_API_URL` 配成 `/api`。

  > **上传文件必须单开一条路由**：base 的 `WebMvcConfig`（`jpfast-starter-web`）把 `/upload/**` 映射到
  > 本地磁盘 / MinIO，该映射由 system 服务承载，网关不路由则一律 404，且前端只表现为图片加载失败、很难定位。

  > **接口文档是唯一不带 `/api` 前缀的一组路径**，所以 `doc-system-service` 那条路由**不写 StripPrefix**：
  > knife4j 的页面会以根路径去请求 `/v3/api-docs/swagger-config` 与 `/webjars/**`，去掉前缀反而 404。
  > Spring Cloud Gateway 的 **WebMVC** 模式**没有** knife4j 文档聚合能力（knife4j 的网关聚合 starter 只支持
  > WebFlux 网关），因此这里不做聚合，只透传 system 服务的文档；flow / demo 的文档需直连各自端口，
  > 若要网关级聚合需另起一个 WebFlux 网关。这些路径仅在非生产环境放行。

  > **`AuthGlobalFilter` 白名单必须写「未去前缀」的原始 URI**：它是 servlet Filter，在网关路由过滤器（StripPrefix）之前执行。
  > 历史配置写成 `/auth/login`（已去前缀形态），与 `/api/**` 对不上，会把登录请求 401 拦掉；现改为 `/api/sys/login`、
  > `/api/sys/getCode`、`/api/sys/needCaptcha`、`/api/sys/phoneLogin`、`/api/sys/sendPhoneCode`，
  > 外加社交登录的 `/api/social/authorize`、`/api/social/callback`（只放行这两步；
  > `bind`/`unbind`/`binds` 要求已登录，**不可**整段放行 `/api/social/**`）。
  > 改动路由前缀时**必须同步改这里**。
- **网关限流规则**：`docker/nacos-config/sentinel/jpfast-gateway-gw-flow-rules.json`，`resource` 取**路由 id**（改路由 id 要同步改这里）。
- **Docker 构建约定**：`docker/*.Dockerfile` 里的 `COPY target/<x>.jar` 必须与对应模块 pom 的 `<finalName>` 一致
  （gateway=`jpfast-cloud-gateway`、system=`jpfast-cloud-system`、flow=`jpfast-cloud-flow`）；
  `docker-compose.yml` 的 `build.context` 必须指向**模块目录**（如 `../jpfast-cloud-biz/jpfast-cloud-system`），
  否则 `COPY target/...` 找不到产物。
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