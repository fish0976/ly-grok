# ly-grok 开发环境一键启动脚本 (Windows PowerShell)
# 使用方式: 右键 -> "使用 PowerShell 运行" 或在终端执行 .\start-dev.ps1

Write-Host "=== ly-grok 开发环境启动 ===" -ForegroundColor Cyan

# Claude API Key —— 不要把真实密钥写死在脚本里。
# 请先在系统环境变量里设置 ANTHROPIC_API_KEY，或在当前终端执行：
#   $env:ANTHROPIC_API_KEY = "sk-ant-..."
if (-not $env:ANTHROPIC_API_KEY) {
    Write-Host "⚠️  未检测到 ANTHROPIC_API_KEY，AI 影像分析会返回 401" -ForegroundColor Yellow
}

Write-Host "正在启动后端 (开发模式 - 使用 H2 数据库)..." -ForegroundColor Green

# 进入 backend 并启动（使用 dev profile）
Set-Location -Path "backend"
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 注意：前端请在另一个终端手动执行：
# cd frontend
# npm run dev
