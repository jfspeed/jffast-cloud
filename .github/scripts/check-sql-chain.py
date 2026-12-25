#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""SQL 初始化链一致性检查（静态：不连数据库、不联网）。

校验三处口径一致，避免「compose 自动播种少了脚本 / 文件名对不上 / 带 BOM 导致首行注释未被识别」：
  1. docker/docker-compose.yml 里 mysql 服务挂到 /docker-entrypoint-initdb.d 与 /seed-sql 的脚本：
     必选 3 个（01-system_sql.sql → 02-flowable_mysql_all.sql → 03-system_init_data.sql）必须启用且按序；
     挂载的宿主机文件必须真实存在；
  2. deploy/seed-sql.sh 按 /seed-sql/*.sql 通配执行（不手写文件名）；
  3. deploy/InitDb.java 默认导入的 SQL 清单与上面 3 个必选脚本同名；
  4. 所有必选 SQL 文件为 UTF-8 无 BOM、非空。

退出码：0 通过 / 1 有不一致 / 2 检查自身没法跑（不是仓库根、读不到文件）。
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

REQUIRED = [
    ("01", "sql/system_sql.sql"),
    ("02", "sql/flowable_schema/flowable_mysql_all.sql"),
    ("03", "sql/system_init_data.sql"),
]
OPTIONAL = ["sql/demo_all.sql", "sql/ai_knowledge.sql"]


def fail_errors(errors):
    for e in errors:
        print("  [FAIL] " + e)


def check(root: Path) -> list[str]:
    errors: list[str] = []
    compose = root / "docker" / "docker-compose.yml"
    seed = root / "deploy" / "seed-sql.sh"
    initdb = root / "deploy" / "InitDb.java"
    for p in (compose, seed, initdb):
        if not p.exists():
            raise SystemExit(f"ERROR: 缺少文件 {p.relative_to(root)}")

    compose_text = compose.read_text(encoding="utf-8")
    # 只取 mysql 服务段（到下一个顶层服务 / volumes 段之前）
    m = re.search(r"^  mysql:\n(.*?)(?=^  [a-z][a-z0-9-]*:\n|^volumes:)", compose_text, re.S | re.M)
    if not m:
        raise SystemExit("ERROR: docker-compose.yml 里找不到 mysql 服务段")
    mysql_block = m.group(1)

    mounts = re.findall(r"^\s*-\s+(\.[^:\s]+):(/[^:\s]+)(?::[a-zA-Z,]+)?\s*$", mysql_block, re.M)
    initdb_mounts = [(src, dst) for src, dst in mounts if dst.startswith("/docker-entrypoint-initdb.d/")]
    seed_mounts = [(src, dst) for src, dst in mounts if dst.startswith("/seed-sql/")]

    if not any(dst.endswith("00-seed-sql.sh") for _src, dst in initdb_mounts):
        errors.append("mysql 未挂载 deploy/seed-sql.sh 到 /docker-entrypoint-initdb.d/00-seed-sql.sh")
    if any(dst.endswith(".sql") for _src, dst in initdb_mounts):
        errors.append("mysql 不应把 .sql 直接挂到 /docker-entrypoint-initdb.d（官方入口默认 latin1，会双重编码）；应只挂 seed-sql.sh")

    seen = {}
    for src, dst in seed_mounts:
        name = dst.rsplit("/", 1)[-1]
        seen[name] = src
        host = (compose.parent / src).resolve()
        if not host.exists():
            errors.append(f"compose 挂载 {src} 指向的文件不存在")
    for prefix, rel in REQUIRED:
        expected = f"{prefix}-{Path(rel).name}"
        if expected not in seen:
            errors.append(f"缺少必选 SQL 挂载：{expected}（{rel}）")
    required_names = [f"{p}-{Path(r).name}" for p, r in REQUIRED]
    if all(n in seen for n in required_names):
        actual = [n for n in sorted(seen) if n[:2].isdigit()]
        if [n for n in actual if n in required_names] != required_names:
            errors.append("必选 SQL 挂载顺序错误，应为 " + " → ".join(required_names))
    for name, src in seen.items():
        if name[:2].isdigit() and name not in required_names:
            base = Path(src).name
            if not any(base == Path(o).name for o in OPTIONAL):
                errors.append(f"未知的可选 SQL 挂载：{name}（{src}）")

    seed_text = seed.read_text(encoding="utf-8")
    if "/seed-sql/*.sql" not in seed_text:
        errors.append("deploy/seed-sql.sh 需按 /seed-sql/*.sql 通配执行")
    if "--default-character-set=utf8mb4" not in seed_text:
        errors.append("deploy/seed-sql.sh 必须显式 --default-character-set=utf8mb4")

    init_text = initdb.read_text(encoding="utf-8")
    for _prefix, rel in REQUIRED:
        p = Path(rel)
        rel_from_sql = str(p.relative_to("sql")).replace("\\", "/")
        if rel_from_sql not in init_text:
            errors.append(f"deploy/InitDb.java 默认清单缺少 {rel_from_sql}")

    for rel in [r for _p, r in REQUIRED] + OPTIONAL:
        f = root / rel
        if not f.exists():
            errors.append(f"SQL 文件不存在：{rel}")
            continue
        raw = f.read_bytes()
        if not raw.strip():
            errors.append(f"SQL 文件为空：{rel}")
        if raw.startswith(b"\xef\xbb\xbf"):
            errors.append(f"SQL 文件带 UTF-8 BOM（首行注释/语句可能不被识别）：{rel}")
        try:
            raw.decode("utf-8")
        except UnicodeDecodeError as exc:
            errors.append(f"SQL 文件不是合法 UTF-8：{rel}（{exc}）")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=".")
    args = parser.parse_args()
    root = Path(args.root).resolve()
    if not (root / "pom.xml").exists() or not (root / "docker").is_dir():
        print("ERROR: --root 必须指向 jffast-cloud 仓库根目录")
        return 2
    errors = check(root)
    if errors:
        fail_errors(errors)
        print(f"FAIL - SQL 初始化链有 {len(errors)} 处不一致")
        return 1
    print("PASS - SQL 初始化链一致（compose 挂载 / seed-sql.sh / InitDb.java / 3 个必选 SQL）")
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    sys.exit(main())