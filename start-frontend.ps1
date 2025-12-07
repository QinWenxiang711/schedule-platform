# 启动前端服务
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$frontendDir = Join-Path $projectRoot "frontend"

Set-Location $frontendDir

if (-not (Test-Path "node_modules")) {
    npm install
}

npm run dev
