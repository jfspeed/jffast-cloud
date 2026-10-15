#!/usr/bin/env bash
#
# 构建 Cloud 前端镜像（供 docker/docker-compose.web.yml 使用）
#
# 为什么不直接写在 compose 里 build：compose 的 build.context **跨不出仓库目录**，
# 而前端源码在另一个仓（Base 前端 jffast-ui）。所以这里先用 docker build 手工构建，
# compose 那边只负责 `image:` 拉本地镜像跑起来。
#
# 用法：
#   bash docker/build-web-image.sh                       # 用默认参数构建 jffast-cloud-web:latest
#   FE_DIR=../jffast-ui-pro bash docker/build-web-image.sh      # 要用 Pro 页面时换前端仓
#   WEB_IMAGE=my-web:1.0 bash docker/build-web-image.sh  # 换个镜像名
#   FE_DIR=../jffast-ui-pro VITE_ENABLE_MULTI_TENANT=true bash docker/build-web-image.sh  # 交付含 tenant 时
#
# ⚠ VITE_* 是**构建期**变量（Vite 编译期替换 import.meta.env），改了必须重新构建；
#   运行时的反代目标由 compose 的 BACKEND_UPSTREAM 控制，改那个不用重建。

set -euo pipefail

# 前端仓位置：默认同工作区的 Base 前端（../jffast-ui，相对本仓根）。
# 想用 Pro 页面就把它指到 Pro 前端仓（../jffast-ui-pro）。
FE_DIR="${FE_DIR:-../jffast-ui}"
WEB_IMAGE="${WEB_IMAGE:-jffast-cloud-web:latest}"
# 对外 API 前缀：网关已把 /api 路由到各微服务（见 README「前端如何对接」）
API_PREFIX="${API_PREFIX:-/api}"
BASE_URL="${BASE_URL:-/}"
# 多租户开关（仅 jffast-ui-pro 前端消费；Base 前端无此开关）：
#   交付含 tenant 模块时（机制三 apply 过 tenant）**必须**设 true —— tenant≠true 时
#   前端 filterProRoutes 会把 proTenantConfig / proSystemTenant 等租户路由整条过滤，
#   库里种子有菜单、后端接口也在，但页面上根本点不进去（租户管理「不可见」）。
#   骨架栈（未交付 tenant）保持 false：显示租户菜单反而点开即 404。
VITE_ENABLE_MULTI_TENANT="${VITE_ENABLE_MULTI_TENANT:-false}"

# 公钥必须与后端 RSA 私钥同一对（不成对 = 页面能开、登录必失败）
if [ -z "${VITE_RSA_PUBLIC_KEY:-}" ]; then
  echo "[FATAL] 请先 export VITE_RSA_PUBLIC_KEY（与后端私钥同对）" >&2
  echo "        生成方式：在后端仓跑 deploy/gen-rsa.sh，取其 RSA_PUBLIC_KEY 值" >&2
  exit 1
fi

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
fe_root="$(cd "$repo_root/$FE_DIR" && pwd)"

echo "前端仓目录：$fe_root"
echo "目标镜像  ：$WEB_IMAGE"
echo "API 前缀  ：$API_PREFIX     页面根路径：$BASE_URL"
echo "多租户开关：$VITE_ENABLE_MULTI_TENANT"

# ⚠ Git Bash（MSYS2）会把「值以 / 开头」的命令行参数就地转成 Windows 路径：
#   `--build-arg VITE_API_URL=/api` 实际传给 docker 的是 C:/Users/<本机用户>/…/git/api。
#   后果：产物里资源路径与接口前缀全带本机路径 → 页面白屏、静态资源 404，
#   而 vite 只在构建日志里警告一句 `base option should start with a slash`，极易漏看。
#   MSYS2_ARG_CONV_EXCL 把这些「值本身是 URL 路径」的参数排除出转换（Linux 上该变量无副作用）。
MSYS2_ARG_CONV_EXCL='VITE_RSA_PUBLIC_KEY=;VITE_BASE_URL=;VITE_API_URL=' docker build \
  -f "$fe_root/Dockerfile" \
  --build-arg "VITE_RSA_PUBLIC_KEY=$VITE_RSA_PUBLIC_KEY" \
  --build-arg "VITE_BASE_URL=$BASE_URL" \
  --build-arg "VITE_API_URL=$API_PREFIX" \
  --build-arg "VITE_ENABLE_MULTI_TENANT=$VITE_ENABLE_MULTI_TENANT" \
  -t "$WEB_IMAGE" \
  "$fe_root"

echo
echo "构建完成。下一步："
echo "  docker network create cloud-net                 # 只需一次"
echo "  docker compose -f docker/docker-compose.yml     --env-file docker/.env up -d --build   # 后端栈"
echo "  docker compose -f docker/docker-compose.web.yml --env-file docker/.env up -d           # 前端栈"
