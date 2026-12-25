# 安全策略

## 支持版本

| 版本 | 支持状态 |
|------|----------|
| 1.0.x | ✅ 当前支持 |

> 当前首发版本为 `1.0.0`（全部 pom 同版本）。仅最新 minor 分支获得安全修复，请尽量升级到最新版本。

## 报告漏洞

请**不要**通过公开 GitHub Issue 报告安全漏洞。

请使用 [GitHub Security Advisories](https://github.com/jfspeed/jffast-cloud/security/advisories/new) 提交私密报告（需在仓库 Settings → Security 打开 "Private vulnerability reporting"）。本仓库不设邮箱渠道——写死的邮件地址一旦域名失效，上报就会石沉大海，而 GitHub 私密报告有送达记录。

报告请包含：

1. 漏洞描述与影响范围
2. 复现步骤 / PoC
3. 受影响版本
4. 建议修复方案（如有）

我们将在 **7 个工作日内**确认收到，并在修复后公开致谢（除非你要求匿名）。

## 安全基线（部署检查）

- 生产环境关闭接口文档：`jffast.swagger.enabled=false`
- **管理员初始口令**：`deploy/init-env.sh` 生成的 `JFFAST_INIT_PASSWORD` 或默认值 `A@123456` 仅用于本地演示；上线前必须替换并在首次登录后改密
- **RSA 密钥对**：必须用 `bash deploy/gen-rsa.sh` 或 `bash deploy/init-env.sh` 生成自己的密钥对并写入 `docker/.env`；禁止使用仓库示例值。更换密钥后重启 `system-service` 与 `gateway`，前端需同步新的 `VITE_RSA_PUBLIC_KEY`
- **内部签名密钥**：`JFFAST_INTERNAL_SIGN_SECRET`（以及可选的 `JFFAST_INTERNAL_SIGN_SECRET_PREVIOUS`）决定网关内部调用签名，泄露即可能伪造内部请求；多服务/多实例必须一致，轮换时用 `_PREVIOUS` 平滑过渡
- **Nacos**：默认关闭鉴权（`NACOS_AUTH_ENABLE` 默认 `false`、`NACOS_AUTH_TOKEN` 默认空）。生产启用鉴权时需为 Nacos 与服务端同时配置 `NACOS_AUTH_TOKEN`、为控制台创建管理员账号，Nacos 不得暴露到公网；控制台端口 8849 只绑回环
- **Redis / MySQL**：使用 `deploy/init-env.sh` 生成随机口令；生产禁止沿用示例值
- **端口暴露**：仅网关 8080 应对公网；system/flow/demo/MySQL/Redis/Nacos 端口默认绑定 `127.0.0.1`，生产应置于内网并收敛安全组
- **网关匿名白名单**（`AuthGlobalFilter`）：保持最小，仅 `登录/验证码/RSA 公钥/社交授权/文件查看/WebSocket` 等必要前缀；新增匿名前缀需在 `GatewayRouteWhitelistTest` 同步并说明理由
- **Sentinel 控制台**：`bladex/sentinel-dashboard` 默认无登录态校验，仅在本机/内网 observability profile 使用，不得暴露
- **CORS**：仅放行可信来源
- **多租户**：本仓库默认不做多租户隔离（Base 无租户拦截器）；需要隔离的部署自行在网关/服务层补齐

## 已知取舍（有意保留，不是缺陷）

1. **默认 profile 面向本地体验**：`docker/.env.example` 与 `init-env.sh` 的默认值只用于本机演示；生产必须替换全部口令与密钥。
2. **内部调用签名使用共享密钥 + 时间戳 + 随机数**：依赖 `JFFAST_INTERNAL_SIGN_SECRET` 在网关与服务间一致；跨信任域部署请通过内网/VPC 隔离。
3. **直连业务端口绕过网关**：system/flow 的 `127.0.0.1:7201/7203` 供本机排障，业务侧仍走 Sa-Token 鉴权；部署时不要把业务端口暴露到公网。

## 已加固项基线

| 配置 | 当前值 | 为什么 |
|------|--------|--------|
| `sa-token.active-timeout` | `7200` | -1（永不过期）会让被踢出/吊销的 token 一直可用 |
| `sa-token.is-log` | `false` | 会话日志会打印账号信息；仅排查问题时临时打开 |
| `sa-token.token-name` | `token` | 网关与所有服务必须一致，否则登录成功但业务接口 401 |
| BCrypt 强度因子 | `12` | OWASP 当前建议下限，写在哈希串里，调整不影响存量口令校验 |
| 内部调用签名时间窗 | 受 `JFFAST_INTERNAL_SIGN_SKEW_SECONDS` 约束 | 防重放窗口，过大削弱防重放效果 |

> `jffast-base/` 内的安全加固项（Flowable XXE 防护、文件受控下载、字典接口边界等）与 [jffast](https://github.com/jfspeed/jffast) 的 `SECURITY.md` 一致；该文件位于 Base 仓库，本仓以 `jffast-base/` 实际代码为准。

## 依赖版本管理

依赖版本统一由 `jffast-base/jffast-bom` 中的 BOM 钉住（`dependencyManagement` 优先级高于传递依赖），改版本只改 BOM 一处。上层模块不要单独写死版本号。