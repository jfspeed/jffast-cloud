#!/usr/bin/env bash
#
# 启动冒烟（CI 与本地共用）：默认栈起来后验证「网关 → System → MySQL/Redis」真正可用。
#
# 前置：docker compose up -d --build --wait 成功（Nacos + MySQL + Redis + Gateway + System 全部 healthy）。
# 用法：bash .github/scripts/smoke-test.sh
# 可用环境变量：GATEWAY_URL（默认 http://127.0.0.1:8080）、JFFAST_INIT_PASSWORD（默认 A@123456）
#
# 校验项：
#   1. 网关 /actuator/health
#   2. 经网关取登录 RSA 公钥（GET /api/sys/rsaPublicKey，匿名可达）→ 证明网关路由 + System 已就绪
#   3. RSA-OAEP(SHA-256 / MGF1-SHA1) 加密 "<毫秒时间戳>:<口令>" 后登录（POST /api/sys/login）
#      → 证明 MySQL 播种成功（admin 账号存在）+ RSA 密钥对成对 + Redis 会话可用
#   4. 携带 token 取菜单路由（GET /api/sys/menu/routes）→ 证明网关鉴权 + Sa-Token 会话键一致
#
# 依赖：bash、curl、openssl、python3（ubuntu-latest 与 macOS 默认都有）。

set -euo pipefail

BASE="${GATEWAY_URL:-http://127.0.0.1:8080}"
PASSWORD="${JFFAST_INIT_PASSWORD:-A@123456}"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

say() { echo "[smoke] $*"; }

# ---------- 1. 网关健康 ----------
say "1/4 网关健康检查：$BASE/actuator/health"
ok=0
for i in $(seq 1 60); do
  if curl -fsS --max-time 5 "$BASE/actuator/health" -o "$work/gw-health.json" 2>/dev/null; then
    ok=1
    break
  fi
  sleep 2
done
if [ "$ok" -ne 1 ]; then
  say "FAIL 网关未就绪（等待 120s）"
  exit 1
fi
cat "$work/gw-health.json"; echo

# ---------- 2. 经网关取 RSA 公钥 ----------
say "2/4 经网关获取登录公钥：$BASE/api/sys/rsaPublicKey"
resp="$(curl -fsS --max-time 10 "$BASE/api/sys/rsaPublicKey")"
echo "$resp" | python3 -c 'import sys,json; d=json.load(sys.stdin); assert d.get("code")==200, d; assert d.get("data"), d; print("  code=200, publicKey bytes(base64) =", len(d["data"]))'
pub_b64="$(echo "$resp" | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"])')"
printf '%s' "$pub_b64" | base64 -d > "$work/pub.der"

# ---------- 3. 加密密码并登录 ----------
say "3/4 登录：POST $BASE/api/sys/login"
payload="$(python3 -c 'import sys,time; print("%d:%s" % (int(time.time()*1000), sys.argv[1]))' "$PASSWORD")"
printf '%s' "$payload" > "$work/plain.txt"
openssl pkeyutl -encrypt -pubin -inkey "$work/pub.der" -keyform DER \
  -in "$work/plain.txt" -out "$work/enc.bin" \
  -pkeyopt rsa_padding_mode:oaep -pkeyopt rsa_oaep_md:sha256 -pkeyopt rsa_mgf1_md:sha1
enc_b64="$(base64 -w 0 < "$work/enc.bin" 2>/dev/null || { base64 < "$work/enc.bin" | tr -d '\n'; })"
body="$(python3 -c 'import json,sys; print(json.dumps({"userName":"admin","password":sys.argv[1]}))' "$enc_b64")"
login_resp="$(curl -fsS --max-time 15 -X POST "$BASE/api/sys/login" -H 'Content-Type: application/json' -d "$body")"
echo "$login_resp" | python3 -c 'import sys,json; d=json.load(sys.stdin); assert d.get("code")==200, d; assert d["data"].get("token"), d; print("  登录成功，token 前缀:", d["data"]["token"][:8])'
token="$(echo "$login_resp" | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["token"])')"

# ---------- 4. 带 token 调业务接口（菜单路由） ----------
say "4/4 携带 token 取菜单路由：GET $BASE/api/sys/menu/routes"
routes="$(curl -fsS --max-time 15 "$BASE/api/sys/menu/routes" -H "token: $token")"
echo "$routes" | python3 -c 'import sys,json; d=json.load(sys.stdin); assert d.get("code")==200, d; data=d.get("data") or []; assert isinstance(data,list) and len(data)>0, "菜单路由为空（数据库未播种？）"; print("  菜单路由条数 =", len(data))'

say "PASS 启动冒烟通过（网关健康 / RSA 公钥 / 登录 / 鉴权菜单）"