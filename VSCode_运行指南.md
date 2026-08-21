# ly-grok 在 VS Code 中的运行指南

## 最推荐的运行方式（2026最新）

### 方式一：使用 VS Code 内置 Java 支持（最稳定）

1. 打开整个 `ly-grok` 文件夹
2. 安装 **Extension Pack for Java** + **Spring Boot Extension Pack**
3. 打开文件：`backend/src/main/java/com/tumorinsight/ai/TumorInsightAiApplication.java`
4. 点击类名上方的绿色 **▶ Run** 按钮
5. 在弹出的配置中设置环境变量：
   - 点击 "Add Configuration"
   - 添加：
     ```json
     "env": {
       "ANTHROPIC_API_KEY": "${env:ANTHROPIC_API_KEY}"
     }
     ```

这种方式通常比终端任务更稳定。

---

### 方式二：使用集成终端（最简单）

1. 按 `Ctrl + `` 打开 VS Code 集成终端
2. 执行以下命令：

```powershell
# 进入 backend 目录
cd backend

# 启动项目（ANTHROPIC_API_KEY 由 settings.json 从系统环境变量透传）
mvn spring-boot:run
```

**重要**：`.vscode/settings.json` 只是把系统环境变量 `ANTHROPIC_API_KEY` 透传给终端，
**不要**把真实密钥写进这个文件（它会被提交到仓库）。请先在 Windows 系统环境变量里设置好 `ANTHROPIC_API_KEY`。

---

### 常见错误及解决办法

#### 错误1: `mvn : 无法将“mvn”识别为 cmdlet...`

**原因**：你的电脑上没有安装 Maven，或者 Maven 没有加入系统环境变量。

**解决方案**（二选一）：

**A. 最简单（推荐新手）**：
- 使用 VS Code 的 Java 扩展直接点击 `TumorInsightAiApplication.java` 上的绿色运行按钮（见方式一）。

**B. 安装 Maven**：
1. 下载 Maven：https://maven.apache.org/download.cgi
2. 解压到 `C:\maven` 之类的位置
3. 把 `C:\maven\apache-maven-3.x.x\bin` 添加到系统环境变量 Path
4. 重启 VS Code 后再试

#### 错误2: 任务执行时设置 ANTHROPIC_API_KEY 报错

**原因**：我们之前创建的复杂任务（用 PowerShell 硬编码设置变量）容易出错。

**解决**：
- 不要再用旧的 "1. 设置 XAI_API_KEY 并启动后端" 任务（该任务已移除硬编码密钥）
- 使用上面推荐的 **方式一** 或 **方式二**

---

### 前端运行

```powershell
cd frontend
npm install          # 第一次运行需要
npm run dev
```

前端默认在 http://localhost:5173

---

### 完整测试流程建议

1. 先用 **方式一**（点击绿色按钮）启动后端
2. 确认后端启动成功（看到 "Started TumorInsightAiApplication"）
3. 再打开新终端运行前端
4. 访问 http://localhost:5173 测试登录和上传功能

---

如果还是报错，请把**完整的错误截图或文字**发给我，我再帮你针对性解决。
