# ChatClient 学习测试用例

本目录包含 Spring AI ChatClient 的完整学习示例，从基础到进阶，帮助你快速掌握 ChatClient 的使用。

## 📚 文件说明

| 文件 | 内容 | 难度 |
|------|------|------|
| `ChatClientBasicTest.java` | 基础用法 | ⭐ 入门 |
| `ChatClientAdvancedTest.java` | 进阶用法 | ⭐⭐ 进阶 |
| `ChatClientToolsTest.java` | 工具调用 | ⭐⭐⭐ 高级 |

---

## 🌟 ChatClientBasicTest - 基础用法

### 包含示例

1. **test01_SimpleCall** - 最简单的调用方式
2. **test02_GetChatResponse** - 获取完整响应对象
3. **test03_WithSystemPrompt** - 设置系统提示词
4. **test04_MultiLineSystemPrompt** - 多行系统提示词
5. **test05_DefaultSystemPrompt** - 默认系统提示词
6. **test06_OverrideDefaultSystem** - 覆盖默认配置
7. **test07_MultiTurnWithoutMemory** - 无记忆的多轮对话
8. **test08_ErrorHandling** - 错误处理

### 快速开始

```java
// 最简单的调用
ChatClient chatClient = ChatClient.builder(chatModel).build();
String response = chatClient.prompt().user("你好").call().content();
```

---

## 🚀 ChatClientAdvancedTest - 进阶用法

### 包含示例

1. **test01_ChatWithMemory** - 对话记忆（多轮对话）
2. **test02_IsolatedConversations** - 隔离的会话
3. **test03_StreamOutput** - 流式输出基础
4. **test04_StreamAndCollect** - 流式输出 + 收集
5. **test05_StructuredOutputSingle** - 返回单个对象
6. **test06_StructuredOutputList** - 返回列表
7. **test07_NestedStructuredOutput** - 嵌套结构
8. **test08_CustomAdvisor** - 自定义 Advisor
9. **test09_MultipleAdvisors** - 多 Advisor 组合
10. **test10_AdvisorParams** - Advisor 参数传递
11. **test11_StreamWithMemory** - 流式 + 记忆组合

### 对话记忆示例

```java
// 创建记忆
MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
    .chatMemoryRepository(new InMemoryChatMemoryRepository())
    .maxMessages(10)
    .build();

// 构建 ChatClient
ChatClient chatClient = ChatClient.builder(chatModel)
    .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
    .build();

// 使用时传入会话 ID
String response = chatClient.prompt()
    .user("你好")
    .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, "session-1"))
    .call().content();
```

### 结构化输出示例

```java
record BookInfo(String title, String author, int year) {}

BookInfo book = chatClient.prompt()
    .user("推荐一本 Java 书籍")
    .call()
    .entity(BookInfo.class);  // 直接返回 Java 对象！
```

---

## 🔧 ChatClientToolsTest - 工具调用

### 包含示例

1. **test01_GetCurrentTime** - 获取时间工具
2. **test02_MathCalculation** - 数学计算工具
3. **test03_TextProcessing** - 文本处理工具
4. **test04_WeatherQuery** - 天气查询工具
5. **test05_MultipleToolClasses** - 多工具组合
6. **test06_ToolsWithSystemPrompt** - 工具 + 系统提示词
7. **test07_ComplexToolReturn** - 返回复杂对象

### 定义工具示例

```java
class MyTools {
    @Tool(description = "获取当前时间")
    public String getCurrentTime() {
        return LocalDateTime.now().toString();
    }
    
    @Tool(description = "计算两数之和")
    public int add(
        @ToolParam(description = "第一个数") int a,
        @ToolParam(description = "第二个数") int b) {
        return a + b;
    }
}
```

### 使用工具示例

```java
MyTools tools = new MyTools();
ToolCallback[] callbacks = ToolCallbacks.from(tools);

String response = chatClient.prompt()
    .user("现在几点了？")
    .toolCallbacks(callbacks)  // 注册工具
    .call().content();
```

---

## 🎯 运行测试

### 前置条件

1. 确保 `application.yml` 配置了正确的 API Key
2. 确保网络能访问 AI 服务

### 运行命令

```bash
# 运行单个测试
mvn test -Dtest=ChatClientBasicTest#test01_SimpleCall

# 运行整个测试类
mvn test -Dtest=ChatClientBasicTest

# 运行所有 ChatClient 测试
mvn test -Dtest=ChatClient*Test
```

### 在 IDE 中运行

1. 右键点击测试方法
2. 选择 "Run 'test01_SimpleCall'"
3. 查看控制台输出

---

## 📝 学习路径建议

```
1. 基础入门（30分钟）
   └── ChatClientBasicTest: test01 → test08

2. 对话记忆（20分钟）
   └── ChatClientAdvancedTest: test01 → test02

3. 流式输出（20分钟）
   └── ChatClientAdvancedTest: test03 → test04

4. 结构化输出（20分钟）
   └── ChatClientAdvancedTest: test05 → test07

5. Advisor 机制（30分钟）
   └── ChatClientAdvancedTest: test08 → test11

6. 工具调用（40分钟）
   └── ChatClientToolsTest: test01 → test07
```

---

## 🔗 相关资源

- [Spring AI 官方文档](https://docs.spring.io/spring-ai/reference/)
- [Spring AI Alibaba 文档](https://github.com/alibaba/spring-ai-alibaba)
- [项目技术文档](../../../../../../docs/AI恋爱大师应用技术文档.md)

---

## 📌 注意事项

1. **API 费用**: 每次测试都会调用 AI 接口，注意 API 使用量
2. **超时设置**: 流式测试有等待时间，请耐心等待
3. **网络环境**: 确保能正常访问 AI 服务
4. **日志查看**: 启用 DEBUG 日志可查看详细调用信息

```yaml
# application.yml
logging:
  level:
    org.springframework.ai: DEBUG
```
