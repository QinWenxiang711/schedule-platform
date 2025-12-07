# 同时启动前后端
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

# 启动后端
Write-Host "启动后端服务..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-ExecutionPolicy Bypass -File '$projectRoot\start-backend.ps1'"

Start-Sleep -Seconds 3

# 启动前端
Write-Host "启动前端服务..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-ExecutionPolicy Bypass -File '$projectRoot\start-frontend.ps1'"
