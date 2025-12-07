# 启动后端服务
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Join-Path $projectRoot "backend"

Set-Location $backendDir
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"

$jarPath = Join-Path $backendDir "target\schedule-platform-0.0.1-SNAPSHOT.jar"
if (Test-Path $jarPath) {
    & "$env:JAVA_HOME\bin\java.exe" -jar $jarPath
} else {
    .\mvnw.cmd spring-boot:run
}
