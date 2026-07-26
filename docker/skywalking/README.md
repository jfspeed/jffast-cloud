# SkyWalking 全链路追踪部署指南

> jpfast Cloud 微服务版可观测性方案：分布式链路追踪 + 拓扑图 + JVM 监控 + 慢接口分析

## 📐 架构

```
   ┌─────────────┐   gRPC 11800    ┌──────────────┐
   │  应用 Pod    │ ───────────────► │   OAP Server │
   │  + Agent    │                  │   (11800)    │
   └─────────────┘                  └──────┬───────┘
                                          │
                                   ┌──────▼───────┐
                                   │Elasticsearch │
                                   │   (9200)     │
                                   └──────┬───────┘
                                          │
                                   ┌──────▼───────┐
                                   │  UI (8088)   │
                                   │  可视化查询   │
                                   └──────────────┘
```

| 组件 | 镜像 | 端口 | 作用 |
|------|------|:----:|------|
| SkyWalking Java Agent | `apache/skywalking-java-agent:9.4.0-java21` | - | 字节码注入，无侵入采集 trace |
| OAP Server | `apache/skywalking-oap-server:9.4.0` | 11800 / 12800 | 接收 agent 上报，聚合分析 |
| UI | `apache/skywalking-ui:9.4.0` | 8088 | Web 可视化 |
| Elasticsearch | `elasticsearch:8.11.1` | 9200 | 链路数据存储 |

## 🚀 部署方式

### 方式 A：完整栈（基础设施 + 应用 + SkyWalking）

```bash
# 1. 下载 agent（首次）
powershell docker/skywalking/download-agent.ps1

# 2. 一键启动全部（Nacos + MySQL + Redis + Gateway + System + SkyWalking）
docker compose -f docker/docker-compose.yml `
               -f docker/docker-compose.skywalking.yml up -d

# 3. 访问 SkyWalking UI
#    http://localhost:8088/skywalking
```

### 方式 B：仅 SkyWalking 基础设施（应用本地启动）

适用场景：开发期应用用 `mvn spring-boot:run` 本地启动，只把 SkyWalking 后端跑在 Docker。

```bash
cd docker/skywalking
docker compose up -d
```

应用启动时加 `-javaagent`：

```bash
# 下载 agent 到本地
powershell docker/skywalking/download-agent.ps1

# 启动 gateway
$env:JAVA_TOOL_OPTIONS="-javaagent:d:/path/to/docker/skywalking/agent/skywalking-agent.jar"
$env:SW_AGENT_NAME="jpfast-gateway"
$env:SW_AGENT_COLLECTOR_BACKEND_SERVICES="localhost:11800"
cd jpfast-cloud-gateway
mvn spring-boot:run

# 启动 system-service
$env:SW_AGENT_NAME="jpfast-system-service"
cd ../jpfast-cloud-biz/jpfast-cloud-system
mvn spring-boot:run
```

## ⚙️ Agent 配置

Agent 通过环境变量配置（docker-compose.skywalking.yml 已注入）：

| 环境变量 | 默认值 | 说明 |
|---------|--------|------|
| `SW_AGENT_NAME` | - | 服务名（必填，用于拓扑图标识） |
| `SW_AGENT_COLLECTOR_BACKEND_SERVICES` | `oap:11800` | OAP gRPC 地址 |
| `SW_AGENT_TRACE_IGNORE_PATH` | `/actuator/**` | 忽略的路径 |
| `SW_AGENT_SAMPLE_N_PER_3_SECS` | 未设置（全量） | 采样率，如 `1000` 表示每 3 秒最多 1000 条 |

更细粒度配置可编辑 `agent/config/agent.config`（下载 agent 后会生成）。

## 📊 验证

1. **UI 访问**：http://localhost:8088/skywalking
2. **General Service** 页面应看到 `jpfast-gateway` + `jpfast-system-service`
3. **Trace** 页面查询请求链路，可见 Gateway → System 的完整 span
4. **Topology** 页面自动生成服务依赖拓扑图

## 🔄 与 Base/Pro 的 Zipkin 关系

| 维度 | Base/Pro（单体） | Cloud（微服务） |
|------|----------------|----------------|
| 默认链路追踪 | Zipkin（`jpfast.web.trace-id.enabled=true`） | SkyWalking |
| TraceId 注入 | `TraceIdFilter` 写 MDC + 响应头 `X-Trace-Id` | Agent 自动注入 |
| 拓扑图 | 无 | 有（自动服务依赖图） |
| JVM 监控 | 无 | 有（CPU/内存/GC） |
| 部署侵入性 | 应用内嵌 | Agent 字节码注入 |

两者**不冲突**，可并存。建议：
- 开发期用 Zipkin（轻量，日志即可看 traceId）
- 生产环境用 SkyWalking（功能全，K8s 友好）

## 🧹 清理

```bash
# 停止并删除容器
docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml down

# 同时删除数据卷（注意：会清空 ES 链路数据）
docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml down -v
```

## 📚 相关文档

- [Apache SkyWalking 官方文档](https://skywalking.apache.org/docs/main/v9.4.0/readme/)
- [Java Agent 配置参考](https://skywalking.apache.org/docs/java-agent/v9.4.0/en/setup/service-agent/java-agent/configuration/)
- [Cloud README](../../README.md#-skywalking-全链路追踪)
