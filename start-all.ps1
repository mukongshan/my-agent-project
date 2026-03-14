# 一键启动三个项目：my-agent (8000) / java-backend (8080) / frontend (5173)
# 用法：在项目根目录执行 .\start-all.ps1 或 右键“使用 PowerShell 运行”

$ErrorActionPreference = "Stop"
$RootDir = $PSScriptRoot
if (-not $RootDir) { $RootDir = Get-Location }

Write-Host "项目根目录: $RootDir" -ForegroundColor Cyan
Write-Host "将依次打开三个新窗口：my-agent -> java-backend -> frontend" -ForegroundColor Cyan
Write-Host ""

# 1. my-agent (Python FastAPI, 端口 8000)，需先激活 conda 环境 Agent310
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$RootDir\my-agent'; conda activate Agent310; Write-Host '=== my-agent (FastAPI :8000) conda=Agent310 ===' -ForegroundColor Green; python -m api.main"

Start-Sleep -Seconds 1

# 2. java-backend (Spring Boot, 端口 8080)
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$RootDir\java-backend'; Write-Host '=== java-backend (Spring Boot :8080) ===' -ForegroundColor Green; mvn spring-boot:run"

Start-Sleep -Seconds 1

# 3. frontend (Vite, 端口 5173)
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$RootDir\frontend'; Write-Host '=== frontend (Vite :5173) ===' -ForegroundColor Green; npm run dev"

Write-Host "已启动三个服务窗口。" -ForegroundColor Green
Write-Host "  my-agent:     http://localhost:8000" -ForegroundColor Gray
Write-Host "  java-backend: http://localhost:8080/api" -ForegroundColor Gray
Write-Host "  frontend:     http://localhost:5173" -ForegroundColor Gray
Write-Host "关闭对应窗口即可停止该服务。" -ForegroundColor Gray
