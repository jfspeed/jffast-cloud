<#
.SYNOPSIS
    下载 SkyWalking Java Agent 到 docker/skywalking/agent 目录
.DESCRIPTION
    使用官方 docker 镜像 apache/skywalking-java-agent 提取 agent 文件。
    若本机无 Docker，可手动从 https://archive.apache.org/dist/skywalking/java-agent/9.4.0/apache-skywalking-java-agent-9.4.0.tgz 下载解压。
.EXAMPLE
    powershell docker/skywalking/download-agent.ps1
#>

$ErrorActionPreference = 'Stop'

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$agentDir = Join-Path $scriptDir 'agent'

if (Test-Path $agentDir) {
    Write-Host "[INFO] agent 目录已存在：$agentDir" -ForegroundColor Yellow
    Write-Host "       如需重新下载，请先删除该目录。" -ForegroundColor Yellow
    exit 0
}

Write-Host "[INFO] 开始下载 SkyWalking Java Agent 9.4.0 ..." -ForegroundColor Cyan

# 优先使用 Docker 镜像提取
$dockerAvailable = $null -ne (Get-Command docker -ErrorAction SilentlyContinue)
if ($dockerAvailable) {
    Write-Host "[INFO] 检测到 Docker，使用官方镜像提取 agent ..." -ForegroundColor Cyan
    New-Item -ItemType Directory -Path $agentDir -Force | Out-Null
    & docker run --rm `
        -v "${agentDir}:/out" `
        apache/skywalking-java-agent:9.4.0-java21 `
        bash -c "cp -r /skywalking/agent/* /out/"
    if ($LASTEXITCODE -eq 0) {
        Write-Host "[OK] Agent 下载完成：$agentDir" -ForegroundColor Green
        Write-Host "     接下来可启动带 SkyWalking 的完整栈：" -ForegroundColor Cyan
        Write-Host "     docker compose -f docker/docker-compose.yml -f docker/docker-compose.skywalking.yml up -d" -ForegroundColor Cyan
        exit 0
    }
    Write-Host "[WARN] Docker 提取失败，回退到手动下载方式。" -ForegroundColor Yellow
}

# 回退：直接下载 tgz（需要 tar 命令）
$tarAvailable = $null -ne (Get-Command tar -ErrorAction SilentlyContinue)
if (-not $tarAvailable) {
    Write-Host "[ERROR] 未检测到 Docker 和 tar，请手动下载：" -ForegroundColor Red
    Write-Host "        https://archive.apache.org/dist/skywalking/java-agent/9.4.0/apache-skywalking-java-agent-9.4.0.tgz" -ForegroundColor Red
    Write-Host "        解压后将 agent 目录放到：$agentDir" -ForegroundColor Red
    exit 1
}

$tgzUrl = 'https://archive.apache.org/dist/skywalking/java-agent/9.4.0/apache-skywalking-java-agent-9.4.0.tgz'
$tgzFile = Join-Path $env:TEMP 'apache-skywalking-java-agent-9.4.0.tgz'

Write-Host "[INFO] 下载 tgz：$tgzUrl" -ForegroundColor Cyan
Invoke-WebRequest -Uri $tgzUrl -OutFile $tgzFile -UseBasicParsing

Write-Host "[INFO] 解压到：$agentDir" -ForegroundColor Cyan
New-Item -ItemType Directory -Path $agentDir -Force | Out-Null
& tar -xzf $tgzFile -C $agentDir --strip-components=1
Remove-Item $tgzFile -Force

Write-Host "[OK] Agent 下载完成：$agentDir" -ForegroundColor Green
