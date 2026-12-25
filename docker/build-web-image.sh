#!/usr/bin/env bash
#
# 构建 Cloud 前端镜像（供 docker/docker-compose.web.yml 使用）
#
# 为什么不直接写在 compose 里 build：compose 的 build.context **跨不出仓库目录**，
# 而前端源码在另一个仓（jffast-ui）。所以这里先用 docker build 手工构建，
# compose 那边只负责 `image:` 拉本地镜像跑起来。
#
# 用法（在 jffast-cloud 仓库根目录）：
#   set -a; . docker/.env; set +a                        # 取出 VITE_RSA_PUBLIC_KEY（与后端同一对）
#   bash docker/build-web-image.sh                       # 用默认参数构建 jffast-cloud-web:latest
#   FE_DIR=/path/to/jffast-ui bash docker/build-web-image.sh   # 前端仓不在 ../jffast-ui 时指定
#   WEB_IMAGE=my-web:1.0 bash docker/build-web-image.sh  # 换个镜像名
#
# ⚠ VITE_* 是**构建期**变量（Vite 编译期替换 import.meta.env），改了必须重新构建；
#   运行时的反代目标由 compose 的 BACKEND_UPSTREAM 控制，改那个不用重建。

set -euo pipefail

# 前端仓位置：默认与 jffast-cloud 并列的 ../jffast-ui（相对本仓根）。
FE_DIR="${FE_DIR:-../jffast-ui}"
WEB_IMAGE="${WEB_IMAGE:-jffast-cloud-web:latest}"
# 对外 API 前缀：网关已把 /api 路由到各微服务（见 README「接前端」）
API_PREFIX="${API_PREFIX:-/api}"
BASE_URL="${BASE_URL:-/}"

# 公钥必须与后端 RSA 私钥同一对（不成对 = 页面能开、登录必失败）
if [ -z "${VITE_RSA_PUBLIC_KEY:-}" ]; then
  echo "[FATAL] 请先 export VITE_RSA_PUBLIC_KEY（与后端私钥同对）" >&2
  echo "        生成方式：在 jffast-cloud 根目录跑 bash deploy/gen-rsa.sh（或 bash deploy/init-env.sh），" >&2
  echo "        再用 set -a; . docker/.env; set +a 导出" >&2
  exit 1
fi

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
fe_root="$(cd "$repo_root/$FE_DIR" && pwd)"

echo "前端仓目录：$fe_root"
echo "目标镜像  ：$WEB_IMAGE"
echo "API 前缀  ：$API_PREFIX     页面根路径：$BASE_URL"

# ⚠ Git Bash（MSYS2）会把「值以 / 开头」的命令行参数就地转成 Windows 路径：
#   `--build-arg VITE_API_URL=/api` 实际传给 docker 的是 <本机用户目录>/…/git/api。
#   后果：产物里资源路径与接口前缀全带本机路径 → 页面白屏、静态资源 404，
#   而 vite 只在构建日志里警告一句 `base option should start with a slash`，极易漏看。
#   MSYS2_ARG_CONV_EXCL 把这些「值本身是 URL 路径」的参数排除出转换（Linux 上该变量无副作用）。
MSYS2_ARG_CONV_EXCL='VITE_RSA_PUBLIC_KEY=;VITE_BASE_URL=;VITE_API_URL=' docker build \
  -f "$fe_root/Dockerfile" \
  --build-arg "VITE_RSA_PUBLIC_KEY=$VITE_RSA_PUBLIC_KEY" \
  --build-arg "VITE_BASE_URL=$BASE_URL" \
  --build-arg "VITE_API_URL=$API_PREFIX" \
  -t "$WEB_IMAGE" \
  "$fe_root"

echo
echo "构建完成。下一步："
echo "  docker compose -f docker/docker-compose.yml     --env-file docker/.env up -d --build   # 后端栈"
echo "  docker compose -f docker/docker-compose.web.yml --env-file docker/.env up -d           # 前端栈"