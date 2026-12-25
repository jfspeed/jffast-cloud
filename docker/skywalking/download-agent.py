"""Download the SkyWalking Java Agent into docker/skywalking/agent.

Port of `docker/skywalking/download-agent.ps1`. Prefers extracting the agent from the official
image (apache/skywalking-java-agent:9.4.0-java21); falls back to the Apache archive tarball,
unpacked with tarfile so no external `tar` is needed.

If this machine has neither Docker nor network access, download the tarball from the URL below
by hand and unpack it so that `agent/` ends up next to this file.

Usage:
  python docker/skywalking/download-agent.py

Exit codes: 0 agent ready, 1 could not fetch (manual instructions printed).
"""

from __future__ import annotations

import shutil
import subprocess
import sys
import tarfile
import tempfile
import urllib.request
from pathlib import Path

VERSION = "9.4.0"
IMAGE = "apache/skywalking-java-agent:" + VERSION + "-java21"
TGZ_URL = (
    "https://archive.apache.org/dist/skywalking/java-agent/"
    + VERSION
    + "/apache-skywalking-java-agent-"
    + VERSION
    + ".tgz"
)

# A console that cannot encode Chinese (e.g. cp437) must not abort the download mid-run.
for _stream in (sys.stdout, sys.stderr):
    try:
        _stream.reconfigure(errors="replace")
    except (AttributeError, ValueError):
        pass


def say(message: str) -> None:
    print(message, flush=True)


def agent_ready(agent_dir: Path) -> int:
    say("[OK] Agent 下载完成：" + str(agent_dir))
    say("     接下来可启动带 SkyWalking 的完整栈：")
    say("     docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml \\")
    say("                    --profile observability up -d --build --wait")
    return 0


def manual_instructions(agent_dir: Path, reason: str) -> int:
    say("[ERROR] " + reason)
    say("       请手动下载：")
    say("        " + TGZ_URL)
    say("        解压后将 agent 目录放到：" + str(agent_dir))
    return 1


def extract_from_docker(agent_dir: Path) -> bool:
    docker = shutil.which("docker")
    if not docker:
        return False
    say("[INFO] 检测到 Docker，使用官方镜像提取 agent ...")
    agent_dir.mkdir(parents=True, exist_ok=True)
    argv = [docker]
    if Path(docker).suffix.lower() in (".cmd", ".bat"):
        argv = ["cmd", "/c", docker]
    argv += [
        "run", "--rm",
        "-v", str(agent_dir) + ":/out",
        IMAGE,
        "bash", "-c", "cp -r /skywalking/agent/* /out/",
    ]
    rc = subprocess.run(argv).returncode
    if rc != 0:
        say("[WARN] Docker 提取失败，回退到手动下载方式。")
        return False
    return True


def download_tarball(agent_dir: Path) -> int:
    say("[INFO] 下载 tgz：" + TGZ_URL)
    tgz = Path(tempfile.gettempdir()) / ("apache-skywalking-java-agent-" + VERSION + ".tgz")
    try:
        with urllib.request.urlopen(TGZ_URL, timeout=120) as response, open(tgz, "wb") as out:
            shutil.copyfileobj(response, out)
        say("[INFO] 解压到：" + str(agent_dir))
        agent_dir.mkdir(parents=True, exist_ok=True)
        with tarfile.open(tgz, "r:gz") as tar:
            for member in tar.getmembers():
                parts = member.name.split("/", 1)
                if len(parts) < 2 or not parts[1]:
                    continue
                member.name = parts[1]
                if hasattr(tarfile, "data_filter"):
                    tar.extract(member, agent_dir, filter="data")
                else:
                    tar.extract(member, agent_dir)
    except Exception as exc:  # noqa: BLE001 - any fetch/unpack failure lands on the manual path
        return manual_instructions(agent_dir, "下载或解压失败：" + str(exc))
    finally:
        tgz.unlink(missing_ok=True)
    return agent_ready(agent_dir)


def main() -> int:
    script_dir = Path(__file__).resolve().parent
    agent_dir = script_dir / "agent"

    if agent_dir.exists():
        say("[INFO] agent 目录已存在：" + str(agent_dir))
        say("       如需重新下载，请先删除该目录。")
        return 0

    say("[INFO] 开始下载 SkyWalking Java Agent " + VERSION + " ...")
    if extract_from_docker(agent_dir):
        return agent_ready(agent_dir)
    return download_tarball(agent_dir)


if __name__ == "__main__":
    sys.exit(main())
