# jffast-cloud 项目规则

> 疾风框架 **Spring Cloud 微服务版**。JAVA 21 + Spring Boot 4.1.1 + Spring Cloud 2025.1.3 + SCA 2025.1.0.0。  
> 最后更新：2026-09-24。结构：协作规范 → 后端规范 → 项目信息。  
> **复用优先**：Base 已提供能力**禁止重写**（同名 Bean 冲突已多次踩坑）；改 Base 先改源仓再 `sync-base.ps1`，**禁止直接改 `jffast-base/` 同步区**。

<!-- BEGIN: 协作规范 -->

# jffast-cloud 协作规范（通用）

> 本节与具体技术栈无关。
> 详细编码约定以 Base 公开 `jffast/docs/开发规范.md` 为准（路径说明见项目信息），本节只定协作纪律。
>
> **术语「私有信息」（统称，两类都算）**
> - **身份类**：姓名、个人邮箱、手机号、账号名、本机用户名
> - **环境类**：本机绝对路径、私有端口、私有项目名、内部域名、内部机制（如同步方式）
>
> 下文一律用「私有信息」指代这两类，不再细分称呼。
> 需要落地的**实际值**一律放 `LOCAL.md`（该文件不入库，必须列入 `.gitignore`）；`AGENTS.md` 里只保留引用，不写值。

## 一、开发原则：先分析再实现

收到功能需求后，**必须先完成需求分析，再动手写代码**。分析至少覆盖：

1. **功能边界** 2. **影响范围**（跨哪些微服务 / 网关路由） 3. **数据模型** 4. **兼容性** 5. **配置方式**（Nacos / yml） 6. **交互与权限**（网关白名单 / 验签） 7. **文档同步**

**禁止**：用户说一个需求就立刻写代码。先输出简洁的分析结论（要点列表），确认后再实现。

## 二、文档同步规则

### 2.1 文档归属

| 归属 | 位置 | 说明 |
|------|------|------|
| 权威编码规范 | Base `docs/开发规范.md`（见项目信息） | 通用约定 |
| 使用者 / 部署 | `README.md` + `docker/` | 快速开始与编排 |
| 使用者文档 | `{{文档站路径}}` | 文档站 |
| AI 规则文件 | 仓库根 `AGENTS.md` | 本文件 |

### 2.2 同步规则

| 变更类型 | 需更新的文档 |
|----------|--------------|
| 新增/修改服务、路由、验签 | 本文件项目信息 + README + 网关路由表 |
| 改 Base | 改源仓 → `sync-base.ps1` → verify |
| 修改端口 / Nacos 约定 | 本文件 |

### 2.3 文档组织规范

- 引用仓库根相对路径；写前确认存在
- 治理类长文在工作区元文档仓维护（**不写入本仓多份副本**）

### 2.4 AI 行为规范（硬性）

1. 改完代码检查文档
2. 改 Base / 同步区纪律见项目信息
3. 新增能力补「后端规范」索引

## 三、AI 规则文件（AGENTS.md）统一约定

- 统一 `AGENTS.md`；锚定权威规范；自足性尽量满足（外部 Base 文档缺口见待填）
- **私有信息零残留**：本机路径、签名密钥样例等 → `LOCAL.md` / 环境变量
- 谁改动谁维护

## 四、提交规范

- `type(scope): description`；提交信息**不含私有信息**；改 Base 后 verify 无漂移再提交

## 五、通用红线

1. 不擅自扩大范围  
2. 不硬编码敏感信息（`sign-secret` 生产必须环境变量）  
3. 不泄露私有信息  
4. 不跳过验证（启动冒烟 / 门禁）  
5. 不吞异常（网关 `catch` 至少 `log.warn`）  
6. 破坏性操作先确认  

<!-- END: 协作规范 -->

<!-- BEGIN: 后端规范 -->

# jffast-cloud 后端通用规范

## 一、复用优先（硬约束）

**Base 已提供的能力禁止重写**；缺口才在 `jffast-cloud-common` 或业务服务自建，并**补进本表**。

### 1.1 可复用能力索引

#### A. Base 能力（优先复用）

| 类别 | 能力 | 位置 | 何时用 |
|------|------|------|--------|
| 基类 / 响应 / 异常 / 工具 / 注解 | 同 Base 全套 | 同步区 `jffast-base/*` 或 Base 权威 §18 | 业务服务标准 CRUD 与横切 |

#### B. Cloud 特有能力

| 类别 | 能力 | 位置 | 何时用 |
|------|------|------|--------|
| 公共 | `UserContext` / `UserContextFilter` / `SignatureUtil` | `jffast-cloud-common` | 下游验签、读 userId |
| 公共 | `SignedInternalCallDetector` | `jffast-cloud-common` | Feign 内部调用放行登录校验 |
| 网关 | `AuthGlobalFilter` / `SentinelGatewayFilter` | `jffast-cloud-gateway` | 鉴权、白名单、限流 |
| 调用 | `FeignUserContextInterceptor` | `jffast-cloud-feign` | 透传 `X-User-Id` / Sign / Trace |
| 配置 | `jffast.cloud.*` | 各服务 yml / Nacos | `internal.sign-secret`、`auth.extra-excludes` |

### 1.2 复用纪律

- 统一 `R`；错误码枚举；权限注解在**适用的服务**使用（见项目信息：非 system 服务 `@SaCheckPermission` 边界）
- 同步区只读；同名 Bean 先全局搜
- 网关白名单写**未去前缀**原始 URI；改路由前缀必须同步改白名单

## 二、开发规范纲要

> 通用以 Base `docs/开发规范.md` 为准；Cloud 差异如下。

### 2.1 分层与职责

业务服务内同 Base；跨服务走网关 + Feign，不直连业务端口（生产）。

### 2.2 服务间身份

- 网关注入 `X-User-Id` + `X-User-Sign`（HmacSHA256）
- 下游 `UserContextFilter` 验签通过才写 `UserContext`
- Feign 透传签名与 trace

### 2.3 事务边界

同 Base：事务在 service；避免事务内远程调用。

### 2.4 数据库

- 默认 MySQL 8；多库驱动在应用 pom 显式声明
- 业务初始化复用 Base SQL 脚本（路径见项目信息）

### 2.5 接口约定

CRUD 路径 = 网关前缀去掉后与 Base 控制器一致（`StripPrefix=1`）；**微服务不设 context-path**。

## 三、测试形态

- 单测 + 至少一条跨服务/鉴权冒烟；声称完成前实跑

## 四、常见坑与已知限制

- **同名 Bean**（曾删 cloud 自带 `traceIdFilter`）
- **`shared-configs` 不生效** → 必须 `spring.config.import: optional:nacos:...`
- **`sa-token.token-name` 与 Redis `database` 全服务一致**（否则登录 200 业务恒 401）
- **非 system 服务 `@SaCheckPermission` 全拒**（权限链依赖 system 进程内能力）

<!-- END: 后端规范 -->

<!-- BEGIN: 项目信息 -->

# jffast-cloud 项目信息

> 通用权威规范：Base 仓 `docs/开发规范.md`（工作区相对路径 `jffast/docs/开发规范.md`）。单仓拉取缺口见待填。  
> **开源边界**：本仓开源**基础框架骨架**（Apache 2.0），**不含** Pro 商业能力；授权交付目录见「交付约定」。

## 一、项目概览

- **定位**：Spring Cloud 微服务；业务模块经 Maven 依赖复用 Base `jffast-system`（零复制）
- **License**：Apache 2.0（骨架）；商业能力仅授权交付
- **技术栈**：Java 21、Spring Boot 4.1.1、Spring Cloud 2025.1.3、SCA 2025.1.0.0、Sa-Token、Nacos、Sentinel、SkyWalking
- **端口与环境**：见下表；MySQL 8、Redis 7、Nacos 8848

### 端口约定表

| 服务 / 组件 | 端口 | 说明 |
|------|:----:|------|
| jffast-gateway | 8080 | API 网关 |
| jffast-system-service | 7201 | 系统管理微服务 |
| jffast-demo-service | 7202 | 示例微服务 |
| jffast-flow-service | 7203 | 工作流微服务 |
| Nacos | 8848 / 9848 | 配置 + 发现 |
| MySQL | 3306 | 默认库 `jffast` |
| Redis | 6379 | 缓存 + Sa-Token 会话 |
| Sentinel Dashboard | 8858 | 可选 |
| SkyWalking OAP / UI | 11800 / 12800、8088 | 链路 |

### 交付约定（商业能力）

- 授权后能力进 `jffast-pro-starters/`（**仅客户私有仓**，禁止进公开分支）
- 该目录视为**第三方依赖勿改**；业务改动放 `jffast-cloud-biz/`
- 作业指导见交付附带的 `PRO-DELIVERY.md`（交付时生成）

## 二、架构与目录结构

```
jffast-cloud/
├── pom.xml
├── jffast-base/                     # Base 同步区（只读）
├── jffast-cloud-common/             # UserContext + Filter + SignatureUtil
├── jffast-cloud-feign/              # Feign 透传 + 解码
├── jffast-cloud-gateway/            # 网关（WebMVC + Sa-Token）
├── jffast-cloud-biz/
│   ├── jffast-cloud-system/         # 系统微服务（复用 Base system）
│   ├── jffast-cloud-demo/           # 示例
│   └── jffast-cloud-flow/           # 工作流（Flowable 8）
└── docker/                          # compose / Nacos / SkyWalking
```

### 服务清单

| spring.application.name | 模块 | 端口 |
|-------------------------|------|:----:|
| `jffast-gateway` | jffast-cloud-gateway | 8080 |
| `jffast-system-service` | jffast-cloud-system | 7201 |
| `jffast-demo-service` | jffast-cloud-demo | 7202 |
| `jffast-flow-service` | jffast-cloud-flow | 7203 |

### 工作流服务要点

- 路由 `/api/flow/**` → `lb://jffast-flow-service`，`StripPrefix=1`；**不设 context-path**
- 与 system **同库**（引擎表与业务同事务）
- 建表顺序：Flowable 脚本 → `system_sql` → `system_init_data` → `flow_sql`（菜单段 **3000–3043**，新段先查占用）

### 服务分层

- **common**：纯工具 + 过滤器；**不**自带 TraceId（用 Base `jffast-starter-web` 的，避免同名 Bean）
- **gateway**：`spring-cloud-starter-gateway-server-webmvc` + 虚拟线程
- **biz**：业务微服务

### 依赖关系

```
gateway / system / demo ──► jffast-cloud-common
system / demo ──► jffast-cloud-feign
system ──► jffast-system（同步区）
各服务 ──► jffast-base/*
```

### Nacos 约定（关键）

- 共享配置 `jffast-common.yml`：**必须** `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP`  
  （**不要用** `shared-configs` / 依赖 `bootstrap.yml` —— 本版本不生效）
- **`sa-token.token-name` 全服务一致**（建议显式写死 `token`，勿只靠共享配置）
- **Redis `database` 全服务一致**（本套 `${REDIS_DATABASE:3}`）
- 各服务独立 `{application.name}.yml`；地址用环境变量

### 服务间调用与权限边界（必读）

1. **非 system 服务写 `@SaCheckPermission` 会全拒**（含超管）——权限链依赖进程内 `jffast-system`；细粒度走网关限权或回调 system
2. **Feign 与需登录接口**：`InternalCallDetector` SPI + `SignedInternalCallDetector`（共享密钥验签）；内部调用**无 Sa-Token 会话**、**不满足** `@SaCheckPermission`；实现 SPI 只能依据不可伪造证据

### Sentinel / SkyWalking

- 规则在 Nacos `SENTINEL_GROUP`；网关 resource = **路由 id**
- Cloud 推荐 SkyWalking；Docker 见 `docker/docker-compose.skywalking.yml`

## 三、环境要求

| 项 | 要求 |
|----|------|
| JDK | 21 |
| Maven | 3.9+ |
| 基础设施 | Nacos、MySQL 8、Redis 7 |

本机路径 / 签名密钥样例见 **`LOCAL.md`**；生产密钥一律环境变量。

编译前：先在 Base 仓 `mvn clean install -DskipTests`（Cloud 依赖 local 产物）。

## 四、开发规范索引

| 主题 | 位置 |
|------|------|
| 通用编码（权威） | Base `docs/开发规范.md`（单仓缺口见待填） |
| 可复用能力索引 | 本文件「后端规范」块 |
| 部署编排 | `README.md`、`docker/` |

## 五、关键文件速查

| 文件 | 说明 |
|------|------|
| `jffast-cloud-gateway/.../application.yml` | 网关路由表（前缀约定见下） |
| `.../filter/AuthGlobalFilter.java` | 鉴权 + 白名单（**未去前缀 URI**） |
| `.../filter/SentinelGatewayFilter.java` | 网关限流 Servlet Filter |
| `jffast-cloud-common/.../UserContextFilter.java` + `SignatureUtil` | 下游验签 |
| `jffast-cloud-feign/.../FeignUserContextInterceptor` | 身份透传 |
| `docker/docker-compose.yml` | Nacos+MySQL+Redis+应用 |
| `docker/nacos-config/` | 共享配置与 Sentinel 样例 |
| `.github/workflows/ci.yml` | CI |

**网关路由摘要**（详见 gateway `application.yml`）：

| 路由 id | 前缀 | 目标 |
|---------|------|------|
| system-service | `/api/sys/**` | `jffast-system-service` `/sys/**` |
| system-social-service | `/api/social/**` | social 回调 |
| flow-service | `/api/flow/**` | flow `/flow/**` |
| demo-service | `/api/demo/**` | demo |
| system-upload-service | `/api/upload/**` | 上传静态映射 |
| system-ws-service | `/api/ws/**` | WebSocket |
| doc-system-service | `/doc.html` 等 | **无 StripPrefix**（仅非生产放行） |

前端 `VITE_API_URL=/api`。改前缀必须同步 **白名单原始 URI** 与限流 resource。

## 六、常见坑与已知限制

1. **同名 Bean → 启动失败**（Boot 默认禁止 override）
2. **`shared-configs` 静默失效** → `spring.config.import` + `optional:`
3. **token-name / Redis database 不一致 → 登录后恒 401**，网关不打业务日志
4. **`AuthGlobalFilter` 白名单必须未去前缀**；`extra-excludes` 必须**逗号分隔字符串**不是 YAML 列表
5. **无 Sa-Token 服务**：`sa-token-core` 为 provided，能力探测隔离
6. **build 不带 clean** 可能不更新胖包内 starter → 改依赖后 clean 打包
7. **多实例**：限流 / `@RateLimit` 进程内；Quartz 云上需集群锁（见工作区验收文档结论）
8. **compose 需要 `docker/.env`**：`MYSQL_PASSWORD` / `REDIS_PASSWORD` / `JFFAST_INTERNAL_SIGN_SECRET` 是 `${VAR:?}` 形态，缺失直接启动失败（部署期 fail-fast，模板见 `docker/.env.example`，`.env` 已 gitignore）。**宿主机直跑服务**（`mvn spring-boot:run`）时必须先 `set -a; . docker/.env; set +a`：yml 里是 `${REDIS_PASSWORD:}` 这类占位，不带就用空口令去连带密码的 Redis，表现为网关起得来、登录后每个接口 401/500。**内部签名密钥没有默认值**：`AuthGlobalFilter` / `UserContextFilter` 在 `JFFAST_INTERNAL_SIGN_SECRET` 为空时构造期抛 `IllegalStateException`（拒绝以空密钥启动）；本地脚本 `run-svc.ps1` 与 CI 已自动注入
9. **Nacos 认证与服务端凭据成对**：compose 默认 `NACOS_AUTH_ENABLE=false`；一旦打开，四个服务的 `NACOS_USERNAME` / `NACOS_PASSWORD` 必须同时给对，否则所有微服务注册被拒（日志是 Nacos 403，不像「网络问题」，容易查错方向）
10. **Sentinel 样例规则的 resource 名**：服务侧 = **StripPrefix 之后**的路径（`/sys/login`），网关侧 = **带 `/api`** 的原始 URI（`/api/sys/login`）——本栈是 SCG **MVC** + 自写 `SentinelGatewayFilter`（`SphU.entry(request.getRequestURI())`），官方 `gw-flow` 规则**不适用**。写 `GET:/sys/user/page` 或 `POST:/auth/login` 这种带请求方法前缀 / 旧路由名的形式永不匹配，规则看着在、实际不拦
11. **基础设施端口默认绑 `127.0.0.1`**（Nacos / MySQL / Redis / Sentinel）；对外只发布网关 8080 与便于排障的 7201 / 7203，生产应删掉后两条或同样加前缀——服务侧除内部签名外无独立鉴权

## 七、待填占位符

| 占位符 | 出现位置 | 缺什么 | 什么条件下能补 |
|--------|----------|--------|----------------|
| `{{文档站路径}}` | 协作规范 §2.1 | 文档站未纳入本仓 | 可写本仓路径时删行 |
| Base `docs/开发规范.md` 单仓副本 | 文首 | 单独 clone 无 Base 权威文档 | 快照 / 子模块后改引用 |

<!-- END: 项目信息 -->
