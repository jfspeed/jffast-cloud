# 贡献指南

感谢您对疾风 Cloud（jffast-cloud）的关注！我们欢迎各种形式的贡献。

> 本仓库是疾风的微服务版。业务代码（`jffast-base/` 下的 Base 模块）与 [jffast](https://github.com/jfspeed/jffast) 同源；
> Cloud 自有代码位于 `jffast-cloud-common`、`jffast-cloud-feign`、`jffast-cloud-gateway` 与 `jffast-cloud-biz/`。
> 前端 [jffast-ui](https://github.com/jfspeed/jffast-ui) 单体与微服务共用。

## 如何贡献

### 报告 Bug

请通过 [GitHub Issues](https://github.com/jfspeed/jffast-cloud/issues) 报告，并包含：

1. **环境信息**：JDK、Maven、Spring Boot / Spring Cloud 版本、Docker Compose 版本、操作系统、数据库版本
2. **复现步骤**：清晰的步骤描述 + 相关配置（`.env` 请脱敏）
3. **期望行为与实际行为**
4. **日志信息**：`docker compose logs` 中的相关片段（请脱敏）

### 提交建议

功能建议同样通过 [GitHub Issues](https://github.com/jfspeed/jffast-cloud/issues) 提交：建议的功能描述、使用场景、期望的实现方式。

### 提交代码

#### 1. Fork 项目

```bash
git clone https://github.com/your-username/jffast-cloud.git
cd jffast-cloud
```

#### 2. 创建分支

```bash
# 仓库默认分支是 master，CI 监听 master / main
git checkout -b feature/your-feature-name
# 或
git checkout -b fix/your-fix-name
```

#### 3. 开发约定

- `jffast-base/` 是随版本发布的 Base 只读快照，**不要直接修改**；Base 侧的问题请到 [jffast](https://github.com/jfspeed/jffast) 反馈。
- Cloud 自有代码：Java 4 空格缩进，类和方法配 Javadoc，使用 Lombok 简化代码。
- 新增微服务参考 `jffast-cloud-biz/jffast-cloud-demo/`（见 README「开发新微服务」）。
- 改路由 / 白名单 / 限流资源名时，同步 `Authorization`/`AuthGlobalFilter` 白名单、`GatewayRouteWhitelistTest` 与限流规则样例。
- `application.yml` 里 Nacos 共享配置必须用 `spring.config.import: optional:nacos:...`（`shared-configs` 在 Spring Cloud 2025 下不生效）。
- `sa-token.token-name` 与 Redis `database` 在网关与所有服务间必须一致，否则登录 200 但业务接口恒 401。
- 改 `sql/` 下脚本时保持名次前缀语义（`01-` / `02-` / `03-`），并同步 `docker/docker-compose.yml` 挂载；`deploy/InitDb.java` 默认清单要保持一致（CI 的 `check-sql-chain.py` 会校验）。
- 改 `docker/` 编排时保持默认栈最小（Nacos + MySQL + Redis + Gateway + System），可选组件放 profile；提交前跑 `cd docker && docker compose config -q` 验证。
- **不要提交** `docker/.env`、任何本机私有配置、密钥、日志或运行日志目录（`.gitignore` 已忽略）。

**提交信息**（[Conventional Commits](https://www.conventionalcommits.org/)）：

```
<type>(<scope>): <description>
```

类型：`feat` / `fix` / `docs` / `style` / `refactor` / `perf` / `test` / `chore`。示例：`feat(gateway): 新增路由`、`fix(system): 修复 Nacos 导入`。

#### DCO 签署（强制）

本项目采用 [Developer Certificate of Origin 1.1](DCO)。每个提交必须包含 `Signed-off-by` 行，署名须与提交作者一致，用 `git commit -s` 自动追加：

```
Signed-off-by: Your Name <your@email.com>
```

你有权按本仓库的 Apache-2.0 许可证提交该代码（引用第三方代码时需确认许可证兼容）。DCO 全文见仓库根 [`DCO`](DCO)；未签署的 PR 会被要求补签。

#### 4. 测试

```bash
# 编译 + 单元测试（首次全量，含 jffast-base 模块）
mvn -B test

# 只跑某个模块及其依赖
mvn -B test -pl jffast-cloud-gateway -am
```

Docker 相关改动请再跑：

```bash
bash deploy/init-env.sh
cd docker
docker compose config -q                                   # 默认栈
docker compose --profile flow config -q                    # + flow
docker compose --profile observability config -q           # + sentinel
docker compose -f docker-compose.yml -f docker-compose.skywalking.yml \
               --profile observability config -q           # + skywalking
docker compose -f docker-compose.web.yml --env-file .env config -q
```

有 Docker 环境时推荐跑一次完整启动冒烟（与 CI 相同步骤，见 `docs/quickstart.md`）：

```bash
cd .. && mvn -B -DskipTests package && cd docker
docker compose up -d --build --wait
bash ../.github/scripts/smoke-test.sh
docker compose down -v
```

公开仓门禁（CI 同样执行）：

```bash
python .github/scripts/public-hygiene.py --self-test
python .github/scripts/public-hygiene.py
python .github/scripts/check-sql-chain.py
```

#### 5. 提交 PR

1. 确保测试与门禁通过
2. 更新相关文档（README / docs/quickstart.md 等）
3. 推送到你的 Fork 并创建 Pull Request，填写标题、改动说明、测试情况，关联 Issue（如有）

## 开发环境

| 依赖 | 版本 |
|------|------|
| JDK | 21+ |
| Maven | 3.9+ |
| Docker + Docker Compose | Docker 24+ / Compose v2 |
| MySQL | 8.0+（或使用 compose 内置） |
| Redis | 7.0+（或使用 compose 内置） |
| Node.js | 22.22.1+（仅前端 `jffast-ui` 需要） |

本地启动步骤见 [docs/quickstart.md](docs/quickstart.md)。

## 项目结构

```
jffast-cloud/
├── jffast-base/                # Base 源码只读快照（勿直接修改）
├── jffast-cloud-common/        # Cloud 公共（UserContext / 过滤器 / 签名）
├── jffast-cloud-feign/         # Feign 客户端 + 请求头透传
├── jffast-cloud-gateway/       # API 网关（WebMVC + 虚拟线程）
├── jffast-cloud-biz/           # 业务服务聚合
│   ├── jffast-cloud-system/    # 系统管理（复用 Base jffast-system）
│   ├── jffast-cloud-flow/      # 工作流（Flowable）
│   └── jffast-cloud-demo/      # 示例微服务模板
├── sql/                        # 数据库脚本（与 Base 同源）
├── deploy/                     # InitDb.java / gen-rsa.sh / seed-sql.sh / init-env.sh
├── docker/                     # Compose 编排、Dockerfile、Nacos/Sentinel/SkyWalking 配置
└── docs/                       # quickstart.md 等
```

## 提交检查清单

- [ ] 代码遵循项目编码约定，已补必要单测
- [ ] `mvn -B test` 通过
- [ ] `public-hygiene.py` 自检与扫描通过、`check-sql-chain.py` 通过
- [ ] 改到 `docker/` 时 compose config 校验通过
- [ ] 文档已更新（Nacos 配置、端口、必填变量等变更）
- [ ] 提交信息符合 Conventional Commits，已 DCO 签署
- [ ] 不包含敏感信息（密码、密钥、`.env`、本机私有配置、本机路径）

## 代码审查

所有 PR 都需经过审查，关注：代码质量与可读性、功能正确性（边界与异常）、多实例/多服务一致性（Redis database、token-name、签名密钥）、安全性（鉴权绕过、敏感信息）、文档一致性。

## 行为准则

参与本项目即表示同意遵守 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。

## 获取帮助

- **文档**：[README](README.md) 与 [docs/quickstart.md](docs/quickstart.md)
- **Issues**：[GitHub Issues](https://github.com/jfspeed/jffast-cloud/issues)
- **Base 单体**：[jffast](https://github.com/jfspeed/jffast) · **前端**：[jffast-ui](https://github.com/jfspeed/jffast-ui)

## 致谢

感谢所有为疾风项目做出贡献的人！