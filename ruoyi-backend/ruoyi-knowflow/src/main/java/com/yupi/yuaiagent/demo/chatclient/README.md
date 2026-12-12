# ChatClient 学习示例

本目录包含 Spring AI ChatClient 的完整学习示例，通过 **HTTP 接口** 方式测试，无需运行 JUnit。

## 🚀 快速开始

### 1. 启动项目
```bash
cd yu-ai-agent
mvn spring-boot:run
```

### 2. 访问接口文档
打开浏览器访问：**http://localhost:8123/api/doc.html**

### 3. 在 Swagger UI 中测试接口

---

## 📚 文件说明

| 文件 | 说明 |
|------|------|
| `ChatClientBasicDemo.java` | 基础用法示例服务 |
| `ChatClientAdvancedDemo.java` | 进阶用法示例服务 |
| `ChatClientToolsDemo.java` | 工具调用示例服务 |
| `DemoTools.java` | 示例工具类定义 |
| `ChatClientDemoController.java` | HTTP 接口控制器 |

---

## 🌟 基础用法接口

| 接口 | 说明 | 测试地址 |
|------|------|----------|
| `/basic/simple` | 最简单的调用 | [点击测试](http://localhost:8123/api/demo/chatclient/basic/simple?message=你好) |
| `/basic/response` | 获取完整响应 | [点击测试](http://localhost:8123/api/demo/chatclient/basic/response?message=1加1等于多少) |
| `/basic/system` | 带系统提示词 | [点击测试](http://localhost:8123/api/demo/chatclient/basic/system?message=什么是SpringBoot) |
| `/basic/role` | 自定义角色 | [点击测试](http://localhost:8123/api/demo/chatclient/basic/role?role=古诗词专家&message=解读床前明月光) |
| `/basic/default` | 默认系统提示词 | [点击测试](http://localhost:8123/api/demo/chatclient/basic/default?message=Java是什么) |
| `/basic/override` | 覆盖默认角色 | [点击测试](http://localhost:8123/api/demo/chatclient/basic/override?newRole=数学老师&message=1加1等于多少) |

---

## 🚀 进阶用法接口

### 多轮对话（带记忆）

**测试步骤：**

```bash
# 1. 创建新会话，获取 chatId
curl "http://localhost:8123/api/demo/chatclient/advanced/session/new"
# 返回: a1b2c3d4-xxxx-xxxx-xxxx-xxxxxxxxxxxx

# 2. 第一轮对话：自我介绍
curl "http://localhost:8123/api/demo/chatclient/advanced/memory?chatId=你的chatId&message=我叫小明"

# 3. 第二轮对话：测试记忆
curl "http://localhost:8123/api/demo/chatclient/advanced/memory?chatId=你的chatId&message=我叫什么名字"
# AI 会记住你叫小明

# 4. 清空记忆
curl -X DELETE "http://localhost:8123/api/demo/chatclient/advanced/session/clear?chatId=你的chatId"
```

### 流式输出（SSE）

```bash
# 流式输出
curl "http://localhost:8123/api/demo/chatclient/advanced/stream?message=讲个笑话"

# 流式 + 记忆
curl "http://localhost:8123/api/demo/chatclient/advanced/stream/memory?chatId=你的chatId&message=你好"
```

### 结构化输出

| 接口 | 说明 | 测试地址 |
|------|------|----------|
| `/advanced/structured/book` | 返回书籍对象 | [点击测试](http://localhost:8123/api/demo/chatclient/advanced/structured/book?topic=Java编程) |
| `/advanced/structured/languages` | 返回语言列表 | [点击测试](http://localhost:8123/api/demo/chatclient/advanced/structured/languages?count=3) |
| `/advanced/structured/love` | 返回恋爱建议 | [点击测试](http://localhost:8123/api/demo/chatclient/advanced/structured/love?problem=不知道怎么追女生) |

---

## 🔧 工具调用接口

| 接口 | 说明 | 测试地址 |
|------|------|----------|
| `/tools/time` | 获取时间 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/time?message=现在几点了) |
| `/tools/calc` | 数学计算 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/calc?message=123加456等于多少) |
| `/tools/weather` | 天气查询 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/weather?message=北京天气怎么样) |
| `/tools/product` | 商品查询 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/product?message=手机多少钱) |
| `/tools/weather-assistant` | 天气助手 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/weather-assistant?message=我要去上海出差需要带什么) |
| `/tools/shopping-assistant` | 购物助手 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/shopping-assistant?message=我想买3部手机总共多少钱) |
| `/tools/all` | 全能助手 | [点击测试](http://localhost:8123/api/demo/chatclient/tools/all?message=现在几点了北京天气怎么样) |

---

## 📖 学习路径

### 第一阶段：基础入门（15分钟）
1. 调用 `/basic/simple` - 了解最简调用
2. 调用 `/basic/system` - 了解系统提示词
3. 调用 `/basic/role` - 尝试不同角色

### 第二阶段：对话记忆（15分钟）
1. 调用 `/advanced/session/new` 创建会话
2. 调用 `/advanced/memory` 进行多轮对话
3. 观察 AI 如何记住上下文

### 第三阶段：流式输出（10分钟）
1. 调用 `/advanced/stream` 体验打字机效果
2. 调用 `/advanced/stream/memory` 组合记忆

### 第四阶段：结构化输出（15分钟）
1. 调用 `/advanced/structured/book` 返回对象
2. 调用 `/advanced/structured/languages` 返回列表
3. 调用 `/advanced/structured/love` 返回复杂结构

### 第五阶段：工具调用（20分钟）
1. 调用 `/tools/time` - 简单工具
2. 调用 `/tools/weather` - 带参数工具
3. 调用 `/tools/shopping-assistant` - 工具 + 角色
4. 调用 `/tools/all` - 多工具组合

---

## 💡 核心概念速查

### ChatClient 构建
```java
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultSystem("系统提示词")
    .defaultAdvisors(advisor1, advisor2)
    .build();
```

### 基础调用
```java
String response = chatClient.prompt()
    .user("用户消息")
    .call()
    .content();
```

### 对话记忆
```java
String response = chatClient.prompt()
    .user("用户消息")
    .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
    .call()
    .content();
```

### 流式输出
```java
Flux<String> flux = chatClient.prompt()
    .user("用户消息")
    .stream()
    .content();
```

### 结构化输出
```java
MyRecord result = chatClient.prompt()
    .user("用户消息")
    .call()
    .entity(MyRecord.class);
```

### 工具调用
```java
String response = chatClient.prompt()
    .user("用户消息")
    .toolCallbacks(tools)
    .call()
    .content();
```

---

## 🔗 相关资源

- [Spring AI 官方文档](https://docs.spring.io/spring-ai/reference/)
- [项目技术文档](../../../../docs/AI恋爱大师应用技术文档.md)
- [Swagger 接口文档](http://localhost:8123/api/doc.html)
