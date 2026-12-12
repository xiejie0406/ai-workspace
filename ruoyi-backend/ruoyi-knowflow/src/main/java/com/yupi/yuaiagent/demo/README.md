# Demo 模块 - 学习示例接口

本目录包含将 test 目录下的测试用例改写为 HTTP 接口的示例代码，
便于通过 Swagger UI 或浏览器直接测试各种功能。

## 📁 目录结构

```
src/main/java/com/yupi/yuaiagent/demo/
├── app/                        # 应用层示例
│   └── LoveAppDemoController   # 恋爱大师应用接口
├── agent/                      # 智能体示例
│   └── YuManusDemoController   # YuManus 智能体接口
├── chatclient/                 # ChatClient 示例
│   ├── ChatClientBasicDemo     # 基础用法
│   ├── ChatClientAdvancedDemo  # 进阶用法
│   ├── ChatClientToolsDemo     # 工具调用
│   └── ChatClientAdvisorDemo   # Advisor 机制
├── rag/                        # RAG 知识库示例
│   └── RagDemoController       # 检索增强生成接口
├── tools/                      # 工具示例
│   └── ToolsDemoController     # 各种工具测试接口
└── config/                     # 配置
    └── DemoConfig              # 公共配置
```

## 🚀 使用方式

### 1. 启动项目

```bash
mvn spring-boot:run
```

### 2. 访问 Swagger UI

打开浏览器访问：**http://localhost:8123/api/doc.html**

### 3. 找到 Demo 接口分组

在 Swagger UI 左侧菜单中，可以看到以下分组：
- **LoveApp 学习示例** - 恋爱大师应用
- **YuManus 智能体示例** - 超级智能体
- **RAG 知识库示例** - 检索增强生成
- **AI 工具示例** - 各种工具测试

## 📋 接口列表

### LoveApp 学习示例 (/demo/app)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/demo/app/chat/memory` | GET | 多轮对话记忆测试 |
| `/demo/app/chat/single` | GET | 单轮对话测试 |
| `/demo/app/chat/stream` | GET | SSE 流式对话测试 |
| `/demo/app/chat/tools/search` | GET | 工具调用 - 联网搜索 |
| `/demo/app/chat/tools/pdf` | GET | 工具调用 - PDF 生成 |
| `/demo/app/chat/rag` | GET | RAG 知识库问答 |

### YuManus 智能体示例 (/demo/agent)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/demo/agent/plan/date` | GET | 约会计划生成任务 |
| `/demo/agent/search/news` | GET | 新闻搜索任务 |
| `/demo/agent/file/create` | GET | 文件生成任务 |
| `/demo/agent/custom` | GET | 自定义任务 |

### RAG 知识库示例 (/demo/rag)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/demo/rag/documents/load` | POST | 加载知识库文档 |
| `/demo/rag/search` | GET | 相似度检索 |
| `/demo/rag/documents/add` | POST | 添加单个文档 |
| `/demo/rag/documents/add-demo` | POST | 批量添加演示文档 |

### AI 工具示例 (/demo/tools)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/demo/tools/search/web` | GET | 联网搜索 |
| `/demo/tools/file/read` | GET | 读取文件 |
| `/demo/tools/file/write` | POST | 写入文件 |
| `/demo/tools/pdf/generate` | POST | 生成 PDF |
| `/demo/tools/scrape/web` | GET | 抓取网页 |
| `/demo/tools/download` | POST | 下载资源 |
| `/demo/tools/terminal/exec` | POST | 执行终端命令 |
| `/demo/tools/list` | GET | 获取工具列表 |

## 🔄 与 test 目录的对应关系

| 原测试文件 | Demo 接口 |
|-----------|----------|
| `agent/YuManusTest.java` | `/demo/agent/*` |
| `app/LoveAppTest.java` | `/demo/app/*` |
| `rag/LoveAppDocumentLoaderTest.java` | `/demo/rag/documents/load` |
| `rag/PgVectorVectorStoreConfigTest.java` | `/demo/rag/*` |
| `tools/WebSearchToolTest.java` | `/demo/tools/search/web` |
| `tools/FileOperationToolTest.java` | `/demo/tools/file/*` |
| `tools/PDFGenerationToolTest.java` | `/demo/tools/pdf/generate` |
| `tools/WebScrapingToolTest.java` | `/demo/tools/scrape/web` |
| `tools/ResourceDownloadToolTest.java` | `/demo/tools/download` |
| `tools/TerminalOperationToolTest.java` | `/demo/tools/terminal/exec` |

## ⚠️ 注意事项

1. **测试环境使用**：部分接口（如终端命令执行）有安全风险，仅限测试环境使用
2. **API Key 配置**：联网搜索等功能需要配置对应的 API Key
3. **超时设置**：AI 接口响应可能较慢，客户端需设置足够的超时时间
4. **流式接口**：SSE 流式接口需要支持 EventSource 的客户端
