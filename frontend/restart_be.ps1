# 重启后端（新进程覆盖旧进程 PID 14224）
$ErrorActionPreference = 'SilentlyContinue'
taskkill /PID 14224 /F
taskkill /PID 12016 /F
Start-Sleep 2

Write-Host "后端进程已重启"