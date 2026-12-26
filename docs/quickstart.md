# 快速上手（Quickstart）

第一次接触 jffast Cloud 的开发者：按本文在本地把微服务栈和前端跑起来（含首次依赖下载约 15–20 分钟）。

| 方式 | 适合 | 需要 | 入口命令 |
| ---- | ---- | ---- | -------- |
| **A Docker 一键（推荐）** | 看效果、联调、演示 | Docker 24+、Compose v2、JDK 21、Maven 3.9+ | `bash deploy/init-env.sh` + `docker compose up -d --build --wait` |
| **B 本地进程** | 改代码、调试（中间件用 Docker 起） | JDK 21、Maven 3.9+、Docker（起中间件） | `mvn spring-boot:run` |
| **C 接入已有中间件** | 团队/本机已有共用的 Nacos、MySQL、Redis | JDK 21、Maven 3.9+、已有 Nacos / MySQL 8 / Redis 7 | 配环境变量 + `java deploy/InitDb.java` + `mvn spring-boot:run` |

默认启动集合：**Nacos + MySQL + Redis + Gateway + System**；Flow 服务、Sentinel 控制台、SkyWalking 均为可选，按需开启。中间件已经由其他项目或团队搭好时不用 Docker，直接看 [方式 C](#方式-c接入已有中间件共用-nacos--mysql--redis)。

---

## 方式 A：Docker 一键（推荐）

### 0. 前提

- **JDK 21+**、**Maven 3.9+**（打包 `target/*.jar`，应用镜像只 `COPY`，不在镜像内编译）
- **Docker 24+ / Docker Compose v2**
- 可选：**Node.js 22.22.1+（推荐 24 LTS）**，用于启动 `jffast-ui`
- 部署脚本（`deploy/*.sh`）依赖 `bash` 与 `openssl`；Windows 请在 **WSL 或 Git Bash** 中执行（纯 PowerShell 写法见文末「Windows 用户（PowerShell）」）

### 1. 生成部署环境变量（一次）

```bash
cd jffast-cloud
bash deploy/init-env.sh
```

生成 `docker/.env`（已 gitignore，不入库）：随机 MySQL / Redis 口令、内部调用签名密钥、文件签名密钥、`NACOS_AUTH_TOKEN`，以及一对 RSA 登录密钥（`RSA_PRIVATE_KEY` / `RSA_PUBLIC_KEY` / 前端构建用的 `VITE_RSA_PUBLIC_KEY`）。

> 也可以手工：`cp docker/.env.example docker/.env`，按注释填写；RSA 密钥对用 `bash deploy/gen-rsa.sh` 生成并粘到 `RSA_PRIVATE_KEY` / `RSA_PUBLIC_KEY` / `VITE_RSA_PUBLIC_KEY` 三行。公私钥必须成对；任一必填项为空，compose 会在解析阶段直接报错（fail-fast）。

### 2. 打包并启动后端栈

```bash
mvn clean package -DskipTests
cd docker
docker compose up -d --build --wait
```

- MySQL 数据卷为空时，容器首启自动以 utf8mb4 播种 `sql/` 下 3 个必选脚本：`system_sql.sql` → `flowable_schema/flowable_mysql_all.sql` → `system_init_data.sql`；**不需要手工导入**。
- 等 `--wait` 返回即表示 Nacos / MySQL / Redis / Gateway / System 全部 healthy（首次构建镜像通常 1–3 分钟）。
- 需要示例模块或 AI 知识库：取消 `docker-compose.yml` 中 `04-demo_all.sql` / `05-ai_knowledge.sql` 两行注释后 `docker compose down -v && docker compose up -d --wait`（仅空卷首启生效）。

### 3. 验证

```bash
curl -fsS http://localhost:8080/actuator/health               # 网关自身
curl -fsS http://localhost:8080/api/sys/rsaPublicKey          # 经网关到 System（登录公钥，匿名可达）
```

或直接跑仓库自带的全链路冒烟（网关健康 → RSA 公钥 → 加密登录 → 带 token 取菜单；需要 `bash`、`curl`、`openssl`、`python3`，Windows 请在 WSL / Git Bash 中执行）：

```bash
bash .github/scripts/smoke-test.sh
```

| 入口 | 地址 |
| ---- | ---- |
| 网关 | <http://localhost:8080> |
| System（仅本机直连） | <http://127.0.0.1:7201/actuator/health> |
| Nacos 控制台（3.x 控制台端口映射） | <http://localhost:8849> |
| 默认账号 | `admin` / `A@123456`（`JFFAST_INIT_PASSWORD` 可覆盖，首次部署请修改） |

### 4. 启动前端（`jffast-ui` 接网关）

> 如果当前还在 `docker/` 目录，先 `cd ..` 回到 `jffast-cloud` 仓库根再执行。前端仓要和 `jffast-cloud` **并列 clone**（默认约定 `../jffast-ui`），不要 clone 到 `jffast-cloud` 仓库内部。

```bash
git clone https://github.com/jfspeed/jffast-ui.git ../jffast-ui
cd ../jffast-ui && npm ci
cat > .env.cloud <<'EOF'
VITE_API_URL=/api
VITE_PROXY_TARGET=http://localhost:8080
EOF
npx vite --mode cloud --port 7211
```

打开 <http://localhost:7211>，用 `admin` / `A@123456` 登录。菜单、权限与 Base 单体一致；`jffast-ui/vite.config.ts` 会按 `.env.cloud` 自动生成 `/api` 代理（`ws: true`，站内通知和 `/api/sys/file/view/{id}` 都走这条规则）。

> `jffast-ui` 默认 dev 端口是 `7201`（`strictPort: true`），会与 Docker 栈里 System Service 的宿主直连端口 `127.0.0.1:7201` 撞车，所以 cloud 下显式用 `--port 7211`。
> 需要 Docker 托管前端（`http://localhost:7205`）时见 README「前端栈（可选）」。

> `jffast-ui` 仓库本身没有 `.env.cloud` 文件，需要像上面这样在本地新建（不要提交到 `jffast-ui` 仓库）。

---

## 方式 B：本地进程调试

### 1. 只起中间件

```bash
cd jffast-cloud
docker compose -f docker/docker-compose.yml up -d --wait nacos mysql redis
```

MySQL 首启已自动播种；若用已有/自备 MySQL，则按 [方式 C](#方式-c接入已有中间件共用-nacos--mysql--redis) 初始化数据库并配置连接，或自行按 `sql/` 顺序导入（见 README「数据库初始化」）。

### 2. 导出环境变量并启动服务

```bash
cd jffast-cloud
mvn clean install -DskipTests        # jffast-base 也会装进本地仓库
set -a; . docker/.env; set +a         # 导出 MYSQL_PASSWORD / REDIS_PASSWORD / 签名密钥 / RSA 密钥等

# 先 System
cd jffast-cloud-biz/jffast-cloud-system && mvn spring-boot:run

# 另开终端：Gateway
cd jffast-cloud-gateway && mvn spring-boot:run
```

网关与 System 连接 Nacos 的地址默认为 `127.0.0.1:8848`，MySQL `127.0.0.1:3306`，Redis `127.0.0.1:6379`，与 `docker/docker-compose.yml` 的 loopback 端口一致。若数据库不是用 compose 起的那份，转到下方「方式 C：接入已有中间件」。

---

## 方式 C：接入已有中间件（共用 Nacos / MySQL / Redis）

团队/本机已经有一套多个项目共用的 Nacos、MySQL、Redis 时，**不需要启动任何中间件容器，也不需要 Docker**：给本项目做好隔离，把地址与口令配给服务，直接启动 System 与 Gateway（以及可选 Flow）。

### 1. 准备隔离资源

多个项目共用同一套中间件时，数据库、Redis 分库、Nacos namespace 都要各用各的，否则会互相串数据/踢会话：

| 资源 | 要做的事 | 为什么 |
| ---- | -------- | ------ |
| **Nacos** | 新建一个**专用 namespace**（记下 namespace ID）；Nacos 开启鉴权时准备可读写的 `NACOS_USERNAME` / `NACOS_PASSWORD` | 服务名（`jffast-gateway`、`jffast-system-service`…）与可选的 `jffast-common.yml` 都在 namespace 内隔离，放在 `public` 里会和其他项目撞服务名/配置 |
| **MySQL** | 新建独立库（如 `jffast_cloud`，字符集 `utf8mb4_general_ci`）；不要和 Base 单体的库或其他项目共用库 | 表结构与种子数据独立；Flowable 引擎表必须在**首次启动前**导入本库 |
| **Redis** | 选一个**未被其他项目占用**的 `REDIS_DATABASE` 序号（默认是 `7`，先和中间件管理员确认没被占用）；有口令就记下 `REDIS_PASSWORD`，无口令则留空 | Sa-Token 会话和缓存按 database 分库，两个项目共用同库会互相覆盖会话（表现为刚登录就掉线） |
| **密钥** | 生成 `JFFAST_INTERNAL_SIGN_SECRET`、`JFFAST_FILE_SIGN_SECRET`（如 `openssl rand -hex 32`，两个值不同）；`RSA_PRIVATE_KEY` / `RSA_PUBLIC_KEY` 可用 `bash deploy/gen-rsa.sh` 生成（本机 dev 调试也可不配，见第 4 步） | 内部签名密钥为空时服务启动失败；RSA 密钥用于登录密码加解密，必须成对 |

> Nacos 地址填 OpenAPI/注册端口（通常是 `8848`；Nacos 3.x 控制台是另一个端口）。项目默认栈使用 Nacos 3.0.3，已实测 Nacos 2.5.4（standalone）也能正常注册与路由；使用其他版本时请确保与 Spring Cloud Alibaba 客户端兼容。

### 2. 初始化数据库（只做一次）

用 `deploy/InitDb.java` 连已有 MySQL，建库并按固定顺序导入 3 个必选脚本（`--with-demo` / `--with-ai` 追加可选模块）：

```bash
cd jffast-cloud
export MYSQL_HOST=10.0.0.10  MYSQL_PORT=3306  MYSQL_DB=jffast_cloud  MYSQL_USER=jffast  MYSQL_PASSWORD='<MySQL 口令>'
java deploy/InitDb.java
```

`InitDb.java` 读 `MYSQL_*` 环境变量，也支持 `--host --port --user --password --db` 参数；库已有表时会拒绝重复导入（要重来先手动删库或换 `--db`）。驱动查找、手工 `mysql` 导入清单见 [README「数据库初始化」](../README.md#数据库初始化不经-docker-自动播种时)。

### 3. 导出环境变量

下面所有变量在**每个要启动的服务所在终端**里都需生效（可以在同一个终端启动，也可以写成不入库的本地 `.env` 文件加载）；`REDIS_DATABASE`、签名密钥、Gateway 与 System 必须完全一致：

```bash
export NACOS_ADDR=10.0.0.11:8848  NACOS_NAMESPACE='<专用 namespace ID>'  NACOS_USERNAME=nacos  NACOS_PASSWORD='<Nacos 口令>'
export MYSQL_HOST=10.0.0.10  MYSQL_PORT=3306  MYSQL_DB=jffast_cloud  MYSQL_USER=jffast  MYSQL_PASSWORD='<MySQL 口令>'
export REDIS_HOST=10.0.0.12  REDIS_PORT=6379  REDIS_DATABASE=7  REDIS_PASSWORD='<Redis 口令，无口令留空>'

export JFFAST_INTERNAL_SIGN_SECRET='<随机串 1>'
export JFFAST_FILE_SIGN_SECRET='<随机串 2>'
export RSA_PRIVATE_KEY='<RSA 私钥>'  RSA_PUBLIC_KEY='<对应公钥>'
export JFFAST_INIT_PASSWORD='<admin 初始口令，可选，默认 A@123456>'
```

PowerShell 用 `$env:变量名='值'` 逐项设置，例如：

```powershell
$env:NACOS_ADDR='10.0.0.11:8848'; $env:NACOS_NAMESPACE='<专用 namespace ID>'; $env:NACOS_USERNAME='nacos'; $env:NACOS_PASSWORD='<Nacos 口令>'
$env:MYSQL_HOST='10.0.0.10'; $env:MYSQL_PORT='3306'; $env:MYSQL_DB='jffast_cloud'; $env:MYSQL_USER='jffast'; $env:MYSQL_PASSWORD='<MySQL 口令>'
$env:REDIS_HOST='10.0.0.12'; $env:REDIS_PORT='6379'; $env:REDIS_DATABASE='7'; $env:REDIS_PASSWORD='<Redis 口令，无口令留空>'
$env:JFFAST_INTERNAL_SIGN_SECRET='<随机串 1>'; $env:JFFAST_FILE_SIGN_SECRET='<随机串 2>'
$env:RSA_PRIVATE_KEY='<RSA 私钥>'; $env:RSA_PUBLIC_KEY='<对应公钥>'
```

> 登录公钥由 System 下发：只在本机 dev 调试且不想先生成 RSA 密钥时，可改为给 System 加 `-Dspring-boot.run.profiles=dev`（或导出 `SPRING_PROFILES_ACTIVE=dev`），启动时会自动生成一次性密钥对并经 `GET /api/sys/rsaPublicKey` 下发；**生产环境 / 多实例部署必须成对配置 `RSA_PRIVATE_KEY` / `RSA_PUBLIC_KEY`**，非 `dev/test` 缺失时 System 直接启动失败。

### 4. 启动服务

```bash
cd jffast-cloud
mvn clean install -DskipTests       # 首次先把 jffast-base 装进本地仓库

# 终端 1：先起 System（环境变量已导出）
cd jffast-cloud-biz/jffast-cloud-system && mvn spring-boot:run

# 终端 2：同样导出环境变量后起 Gateway
cd jffast-cloud-gateway && mvn spring-boot:run
```

- 也可以在 IDE 里跑对应主类：把第 3 步变量填进 Run Configuration 的 Environment variables；或 `mvn clean package -DskipTests` 后 `java -jar .../target/*.jar`。
- 只在本机 dev 调试、未配 RSA 密钥时，System 改用 `mvn spring-boot:run -Dspring-boot.run.profiles=dev`；Gateway 不需要 RSA。
- 默认端口：System `7201`（直连健康 <http://127.0.0.1:7201/actuator/health>），Gateway `8080`（健康 <http://localhost:8080/actuator/health>、登录公钥 <http://localhost:8080/api/sys/rsaPublicKey>）。本机端口被占用时给对应服务加 `--server.port=<端口>`（`mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=7211`），前端 `VITE_PROXY_TARGET` 跟着改。
- 可选 Flow 服务：用同一组环境变量进入 `jffast-cloud-biz/jffast-cloud-flow` 启动，默认端口 `7203`；不启动时 `/api/flow/**` 返回 503，不影响登录与系统管理。
- 前端与验证同方式 A：在 `jffast-ui` 的 `.env.cloud` 里把 `VITE_PROXY_TARGET` 指向你的 Gateway（默认 `http://localhost:8080`），`npx vite --mode cloud --port 7211`；然后访问 `http://localhost:7211`，账号 `admin` / `JFFAST_INIT_PASSWORD`（默认 `A@123456`）。

---

## 可选组件

### Flow 服务（工作流）

```bash
cd jffast-cloud/docker
docker compose --profile flow up -d --build --wait
# 本机直连查看健康：http://127.0.0.1:7203/actuator/health
```

Flow 与 System 同库；不启动 Flow 时，网关到 `/api/flow/**` 的请求会返回 503，不影响登录与系统管理功能。

### Sentinel 控制台（限流可视化）

```bash
# 先让应用连到控制台：在 docker/.env 里取消注释 SENTINEL_DASHBOARD=sentinel:8858（默认不连控制台）
docker compose --profile observability up -d
# 控制台：http://localhost:8858 （默认账号 sentinel / sentinel）
```

限流规则由 Nacos（`group = SENTINEL_GROUP`）推送，服务**不依赖**控制台即可启动并生效（默认 `SENTINEL_DASHBOARD=127.0.0.1:8858`，控制台缺席只会心跳失败，不影响启动与限流）；示例规则见 `docker/nacos-config/sentinel/`，在 Nacos 控制台新建对应 data-id 后生效。

### SkyWalking 链路追踪

```bash
python docker/skywalking/download-agent.py
docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml \
               --profile observability up -d --build --wait
# UI：http://localhost:8088/skywalking
```

### Nacos 共享配置（可选）

在 Nacos 控制台新建 `data-id = jffast-common.yml`、`group = DEFAULT_GROUP`，内容参考 `docker/nacos-config/jffast-common.yml`。所有服务用 `spring.config.import: optional:nacos:jffast-common.yml?group=DEFAULT_GROUP` 引入：不建也能启动，建了重启后生效。

---

## 默认地址速查

| 服务 | 地址 |
| ---- | ---- |
| Gateway | <http://localhost:8080> |
| Gateway 健康检查 | <http://localhost:8080/actuator/health> |
| System 路由 | <http://localhost:8080/api/sys/**>（匿名可达前缀：`/api/sys/login`、`/api/sys/rsaPublicKey`、`/api/sys/getCode` 等） |
| Flow 路由（启用 Flow 后） | <http://localhost:8080/api/flow/**> |
| 前端页面（jffast-ui dev） | <http://localhost:7211>（`--port 7211`；7201 被 System 直连占用） |
| 前端页面（Docker 前端栈） | <http://localhost:7205> |
| Nacos 控制台 | <http://localhost:8849> |
| MySQL / Redis | `127.0.0.1:3306` / `127.0.0.1:6379` |
| Sentinel 控制台 | <http://localhost:8858> |
| SkyWalking UI | <http://localhost:8088/skywalking> |

---

## Windows 用户（PowerShell）

`deploy/*.sh` 是 bash 脚本，Windows 上任选一种方式执行 `init-env.sh`：

- 已装 WSL：`wsl bash deploy/init-env.sh`
- 已装 Git Bash：在 Git Bash 里 `cd` 到 `jffast-cloud` 仓库根执行 `bash deploy/init-env.sh`
- 两者都没有：先安装 WSL 或 Git for Windows（Git Bash 自带 `bash` / `openssl`）

生成 `docker/.env` 后，Docker 相关命令在 PowerShell 里与 bash 相同（直接运行 `docker compose ...` 即可）。

方式 B 本地起服务时，PowerShell 加载 `docker/.env` 到当前进程环境变量：

```powershell
Get-Content docker/.env | Where-Object { $_ -match '^\s*[^#\s=]+=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($name.Trim(), $value, 'Process')
}
```

方式 C 接入已有中间件时没有 `docker/.env`，按方式 C 第 3 步用 `$env:变量名='值'` 逐项设置（注意每个新开的 PowerShell 终端都要重新设置）。

创建 `.env.cloud`（先回到 `jffast-cloud` 仓库根，且 `../jffast-ui` 已 clone 并执行过 `npm ci`）：

```powershell
@'
VITE_API_URL=/api
VITE_PROXY_TARGET=http://localhost:8080
'@ | Set-Content ..\jffast-ui\.env.cloud -Encoding ascii
```

启动前端：`npx vite --mode cloud --port 7211`，打开 <http://localhost:7211>。

---

## 常见问题

1. **`docker compose up` 报 `必须设置 NACOS_AUTH_TOKEN` / `RSA_PRIVATE_KEY` 等**
   没有生成 `docker/.env`，或必填项为空。执行 `bash deploy/init-env.sh`；已有 `.env` 要重生成时加 `--force`。
2. **Nacos 还没就绪 / Gateway 一直重启**
   Nacos 3.x 首次启动较慢（`start_period` 60s），`--wait` 会等到 healthy；查看日志 `docker compose logs -f nacos`。Nacos 控制台在 <http://localhost:8849>（8848 是 OpenAPI/注册端口）。
3. **登录失败 / 提示解密错误**
   确认网关、System 健康且 `GET /api/sys/rsaPublicKey` 有返回；确认 `RSA_PRIVATE_KEY` / `RSA_PUBLIC_KEY` 成对，前端镜像或 `.env.cloud` 对应的 `VITE_RSA_PUBLIC_KEY` 是同一对公钥；`admin` 口令以 `JFFAST_INIT_PASSWORD`（默认 `A@123456`）为准。
4. **登录 200，但业务接口一律 401**
   网关与 System 的 Redis 不是同一个 / 口令不一致，或 `sa-token.token-name`、Redis `database` 不一致。检查 `docker/.env` 的 `REDIS_PASSWORD` 是否被 `set -a; . docker/.env; set +a` 导出到本地进程；方式 C 接入已有中间件时确认 Gateway、System 的 `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` / `REDIS_DATABASE` 完全一致，且该 database 没和其他项目撞库（见下方第 10 条）。
5. **`Table 'jffast.xxx' doesn't exist` 或菜单为空**
   数据库没有播种或播种不全。Docker 路径：确认 `docker compose up` 时数据卷为空（旧卷不会重跑 initdb，`docker compose down -v` 后重来）；本地路径：按 README「数据库初始化」跑 `java deploy/InitDb.java`（方式 C 带上 `MYSQL_*` 环境变量或 `--host/--port/--user/--password/--db` 参数）。Flowable 表必须在首次启动前导入。
6. **端口被占用（3306 / 6379 / 8848 / 8849 / 7201 / 7203 / 8858 / 8080 / 8888 / 7205 / 7211）**
   停掉本机占用进程，或改 `docker/.env` 中的端口映射变量（`WEB_HOST_PORT` 等）与 compose 端口。前端 dev 端口必须避开 `7201`（System Service 直连端口）。
7. **镜像构建报 `COPY ... target/*.jar` 源不存在**
   先执行 `mvn clean package -DskipTests`（或 `mvn clean install -DskipTests`）。
8. **需要重置数据 / 重跑 SQL**
   `cd docker && docker compose down -v` 会同时删除 MySQL/Nacos/Redis 数据卷，再 `docker compose up -d --build --wait` 会重新播种。
9. **前端页面能打开但接口 404 / 通知不推送**
   确认 `.env.cloud` 中 `VITE_API_URL=/api`、`VITE_PROXY_TARGET=http://localhost:8080`，并以 `npx vite --mode cloud --port 7211` 启动（不要用默认 development 模式，否则代理仍指向单体的 `/jffast-api` → 7200；也不要占用 7201，那是 System 直连端口）。生产 nginx 反代 `/api` 时需转发 `Upgrade` / `Host` 头。
10. **接入已有中间件（方式 C）启动报错：服务注册到别处、刚登录就掉线、或内部调用 401/403**
    - 服务注册/配置串到别的项目：确认所有服务的 `NACOS_ADDR` 是同一套 Nacos，并设置同一个专用 `NACOS_NAMESPACE`（填 namespace **ID** 而不是显示名）；已有 Nacos 开启鉴权时还要配上 `NACOS_USERNAME` / `NACOS_PASSWORD`。
    - 刚登录就掉线 / 登录后 401：Gateway 与 System 的 `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` / `REDIS_DATABASE` 要一致，且 `REDIS_DATABASE` 选一个没被其他项目占用的序号。
    - 网关到下游 401/403 或 Feign 调用失败：确认 Gateway 与 System（以及 Flow 等）的 `JFFAST_INTERNAL_SIGN_SECRET` 是同一个非空值；文件验签/多实例还要保证 `JFFAST_FILE_SIGN_SECRET` 一致。
    - Nacos 连接超时 / 鉴权失败：`NACOS_ADDR` 填 Nacos 注册/OpenAPI 端口（通常 `8848`），不是控制台端口；确认本机能访问该地址。

---

## 下一步

- 完整部署、Nacos / Sentinel / SkyWalking 配置：[README.md](../README.md)
- 参与贡献：[CONTRIBUTING.md](../CONTRIBUTING.md)
- Base 单体版：[jffast](https://github.com/jfspeed/jffast) · 前端：[jffast-ui](https://github.com/jfspeed/jffast-ui)