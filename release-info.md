# 发布信息 · jffast-cloud V2

> 本文件是**发布工件与升级操作口径**。功能亮点叙述见 [docs/release-highlights.md](docs/release-highlights.md)。

## 1 版本标识

| 项 | 值 |
|----|----|
| 组件 | `jffast-cloud`（微服务交付形态：网关 + system / demo / flow 三服务 + Nacos / Sentinel / SkyWalking 集成） |
| 发布轮次 | **V2**（第 2 轮功能发布） |
| 本包版本 | `1.0.0`（与 Base 首发对齐；未公开发布，对外交付以「轮次 + 截止提交」标识） |
| 收录范围 | 至 `ecc0ff2`（2026-10-06），共 40 个提交 |
| 许可证 | 私有（授权客户经机制三交付） |
| 上游 | Base 源码经同步区内联 `jffast-base/`；商业能力由 Pro 侧按需交付 |

## 2 轮次划分依据

| 轮次 | 时间 | 里程碑 |
|------|------|--------|
| V1 | 2026-05-28 ~ 2026-09-07 | 网关 + 三服务骨架成型；Feign 与全局异常码；**base 源码内联为同步区**（切断 parent 依赖）；网关共享密钥签名头 `X-User-Sign` 验用户身份；Nacos / Sentinel / SkyWalking 接入；Docker Compose 与 CI 健康检查 |
| **V2（本包）** | 2026-09-08 ~ 2026-10-06 | 品牌统一 `cn.jfspeed`；Base 镜像多轮跟进（OAuth2 客户端、错误码枚举、定时任务归属、WebSocket、演示模式、开源收尾署名）；**每服务独立 quartz `instanceName`** + 可配置初始密码；CI 模块路径与健康门禁修正；`cloud-common` 移除 demo 端点；flow 端点门禁 + 网关路由/白名单一致性测试；Redis database `3 → 7`；单体 vs 微服务权衡 ADR |

## 3 组件与版本矩阵

| 模块 | 职责 |
|------|------|
| `jffast-cloud-gateway` | 路由、鉴权前置、`X-User-Sign` 签发/校验、Sentinel 限流入口 |
| `jffast-cloud-common` | 服务间通用契约（**本包起不含 demo 端点**） |
| `jffast-cloud-feign` | Feign 客户端与降级 |
| `jffast-cloud-system` / `-demo` / `-flow` | 系统、示例、工作流三个可运行服务 |
| `jffast-base/` | Base 源码只读镜像（同步脚本维护，禁止直接改） |
| `docker/` | `docker-compose.yml`、`docker-compose.skywalking.yml`、`gateway.Dockerfile`、`system-service.Dockerfile`、`flow-service.Dockerfile`、`nacos-config/`、`skywalking/` |

运行时：JDK 21 / Spring Boot 4.1.1 / Spring Cloud（版本见根 `pom.xml` 的 `spring-cloud.version`）。

## 4 端口与运行前提

| 项 | 值 |
|----|----|
| 网关 | `8080` |
| system / demo / flow 服务 | `7201` / `7202` / `7203` |
| Nacos | 见 `docker/docker-compose.yml` |
| MySQL | 库 `jffast`（三服务共库；`MYSQL_DB` 覆盖） |
| Redis | database **`7`**（本包从 `3` 改来，避免与工作区其他项目冲突） |
| RSA | `RSA_PUBLIC_KEY` / `RSA_PRIVATE_KEY` 成对注入（网关与服务都要有） |
| 内部签名 | 网关与服务共享 `X-User-Sign` 密钥，经 compose 环境变量透传（本包修正） |

## 5 升级步骤

1. **品牌重命名（V2 破坏性）**：包根 `cn.jfspeed`、构件 `jffast-*`、API 前缀 `/jffast-api`、yml 根键 `jffast:`、环境变量 `JFFAST_*`；网关路由中的服务名与转发路径同步替换。
2. **Redis database 变更（3 → 7）**：升级时清理旧 db 3 的会话/缓存，否则老 token 与限流计数残留在旧库。
3. 中间件引导：先起 Nacos，导入 `docker/nacos-config/` 配置，再起服务；启用链路追踪时叠加 `docker-compose.skywalking.yml`。
4. 定时任务：每服务独立 quartz `instanceName`（本包修正），共库场景不再互相抢/重复触发；`sys_job.service_name` 归属需按服务填写。
5. `cloud-common` 去掉了 demo 端点：依赖它的自定义服务改为直接依赖 `jffast-cloud-demo` 或自建端点。
6. 数据库脚本：按 Base 侧全量脚本执行；工作流服务额外需要 flow / flowable 表。

## 6 发布前待办与校验清单

- [ ] 各服务 `mvn clean package` 通过；`docker compose up` 后健康检查全绿
- [ ] 网关路由与服务实际端点一致性测试通过（本包新增）
- [ ] 越权用例：绕过网关直连服务的受限端点必须拒绝（flow 门禁测试）
- [ ] 同步区与 Base 无漂移
- [ ] 冒烟：登录（RSA + `X-User-Sign` 透传）、system CRUD、流程发起与审批、Feign 降级
- [ ] 交付客户前在**全新仓副本**演练一遍引导链（Nacos → DB → 服务 → 前端）
- [ ] 本仓无 git tag：交付单写清「轮次 V2 + 截止提交 `ecc0ff2`」

## 7 已知限制

- 三服务共库（`jffast`）为交付便利取向，非最终形态；拆库需按客户场景另做数据迁移（见 ADR）。
- 商业能力（多租户 / 数据权限 / 页面设计 / OAuth2 授权服务器）不在本仓默认装配，按授权经交付脚本注入。
- Sentinel 样本规则已清理，剩余规则需按客户流量重新配置。
