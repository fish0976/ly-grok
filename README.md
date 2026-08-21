# ly-grok - AI 肿瘤辅助分析平台

**ly-grok** —— 生产级全栈 AI 肿瘤影像辅助诊断平台

## 技术栈

**后端**
- Java 21 + Spring Boot 3.3 + Maven
- Spring Security + JWT
- MySQL + Redis
- MinIO 对象存储
- Claude Opus 5（Anthropic 多模态模型）
- 异步任务 + 限流

**前端**（待生成）
- React 18 + TypeScript + Vite + Ant Design / Tailwind
- ECharts 可视化

**基础设施**
- Docker Compose 一键启动

## 核心功能

1. 用户注册 / 登录 / 个人信息管理
2. 医学影像上传（支持拖拽、多图）
3. Claude Opus 5 AI 肿瘤分析（位置、大小、形态、恶性概率、建议）
4. 分析历史记录与详情
5. 数据可视化仪表盘

## 环境变量配置（重要）

1. 复制环境变量模板：
   ```bash
   cp .env.example .env
   ```

2. 编辑 `.env` 文件，填入你自己的 **ANTHROPIC_API_KEY**（在 https://console.anthropic.com/settings/keys 申请）。

## 本地启动

### 1. 启动基础设施

```bash
docker-compose up -d mysql redis minio
```

### 2. 启动后端（开发模式）

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

访问：
- Swagger: http://localhost:8080/api/swagger-ui.html
- H2 Console (dev): http://localhost:8080/api/h2-console

**注意**：首次运行前请确保已设置 `.env` 中的 `ANTHROPIC_API_KEY`。

## 项目状态（2026年最新）

**后端**：核心功能已完善
- 支持**多张图片**同时上传分析
- Claude Opus 5 异步肿瘤影像分析（支持多图，图片以 base64 直传）
- 完整的用户体系 + 限流 + 历史记录管理
- 详情页可查看原始上传影像（带预签名URL）

**前端**：基础可用 + 持续优化中
- 支持多文件拖拽上传
- 实时状态轮询（详情页自动刷新）
- 仪表盘 + ECharts 可视化
- 分析历史与详情页

运行前端：
```bash
cd frontend
npm install
npm run dev
```

前端默认代理到后端 `http://localhost:8080`。
