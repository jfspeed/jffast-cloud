#!/usr/bin/env bash
#
# 生成 jffast-cloud 本机部署用的 docker/.env（已 gitignore，不会入库）。
#
# 生成内容：随机 MySQL / Redis 口令、内部调用签名密钥、NACOS_AUTH_TOKEN，以及一对 RSA 登录密钥
# （RSA_PRIVATE_KEY / RSA_PUBLIC_KEY / VITE_RSA_PUBLIC_KEY）。
#
# 用法（在 jffast-cloud 仓库根目录，或任意目录执行均可——脚本按自身位置定位仓库）：
#   bash deploy/init-env.sh            # docker/.env 不存在时生成；已存在则跳过
#   bash deploy/init-env.sh --force    # 覆盖重生成（注意：更换 RSA 密钥后前端公钥需同步更新）
#
# 依赖：openssl（Linux / macOS 自带；Windows 可在 Git Bash / WSL 中执行）。

set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
env_file="$repo_root/docker/.env"
force=0
if [ "${1:-}" = "--force" ]; then
  force=1
fi

if [ -f "$env_file" ] && [ "$force" -ne 1 ]; then
  echo "[SKIP] 已存在 $env_file（如需覆盖请加 --force）"
  exit 0
fi

if ! command -v openssl >/dev/null 2>&1; then
  echo "[FATAL] 未找到 openssl，请先安装 openssl（或按 docker/.env.example 手工填写 docker/.env）" >&2
  exit 1
fi

mysql_pw="$(openssl rand -hex 16)"
redis_pw="$(openssl rand -hex 16)"
sign_secret="$(openssl rand -hex 32)"
file_sign_secret="$(openssl rand -hex 32)"
nacos_token="$(openssl rand -base64 48 | tr -d '\n')"

tmp_dir="$(mktemp -d)"
trap 'rm -rf "$tmp_dir"' EXIT
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$tmp_dir/key.pem" 2>/dev/null
private_key="$(openssl pkcs8 -topk8 -nocrypt -in "$tmp_dir/key.pem" -outform DER | base64 | tr -d '\n')"
public_key="$(openssl rsa -in "$tmp_dir/key.pem" -pubout -outform DER 2>/dev/null | base64 | tr -d '\n')"

umask 077
cat > "$env_file" <<EOF
# 由 deploy/init-env.sh 生成 $(date '+%Y-%m-%d %H:%M:%S') —— 含密钥，切勿提交（已 gitignore）
MYSQL_PASSWORD=${mysql_pw}
#MYSQL_DB=jffast
REDIS_PASSWORD=${redis_pw}
JFFAST_INTERNAL_SIGN_SECRET=${sign_secret}
JFFAST_FILE_SIGN_SECRET=${file_sign_secret}
JFFAST_SECURITY_TRUSTED_PROXIES=172.16.0.0/12
#JFFAST_INIT_PASSWORD=A@123456

# RSA 登录密钥对（后端解密 / 前端加密必须同一对）
RSA_PRIVATE_KEY=${private_key}
RSA_PUBLIC_KEY=${public_key}
VITE_RSA_PUBLIC_KEY=${public_key}

# Nacos 鉴权 token（NACOS_AUTH_ENABLE 默认 false，但 compose 要求该变量非空）
NACOS_AUTH_TOKEN=${nacos_token}

# ---- 前端栈 ----
WEB_IMAGE=jffast-cloud-web:latest
WEB_HOST_PORT=7205
BACKEND_UPSTREAM=http://gateway:8080
API_PREFIX=/api

# Sentinel 控制台（可选）：启用 --profile observability 后取消注释并重启应用容器
#SENTINEL_DASHBOARD=sentinel:8858
EOF
chmod 600 "$env_file" 2>/dev/null || true

echo "[OK] 已生成 $env_file"
echo "     下一步：mvn clean package -DskipTests && cd docker && docker compose up -d --build --wait"