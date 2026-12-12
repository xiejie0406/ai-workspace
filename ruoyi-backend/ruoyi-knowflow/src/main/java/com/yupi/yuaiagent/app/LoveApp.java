package com.yupi.yuaiagent.app;



import com.yupi.yuaiagent.advisor.MyLoggerAdvisor;

import com.yupi.yuaiagent.advisor.ReReadingAdvisor;

import com.yupi.yuaiagent.chatmemory.FileBasedChatMemory;

import com.yupi.yuaiagent.rag.LoveAppRagCustomAdvisorFactory;

import com.yupi.yuaiagent.rag.QueryRewriter;

import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.client.advisor.MessageChatMemoryAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor;

import cn.knowflow.vendor.springai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;

import cn.knowflow.vendor.springai.chat.memory.ChatMemory;

import cn.knowflow.vendor.springai.chat.memory.InMemoryChatMemoryRepository;

import cn.knowflow.vendor.springai.chat.memory.MessageWindowChatMemory;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.chat.model.ChatResponse;

import cn.knowflow.vendor.springai.tool.ToolCallback;
import cn.knowflow.vendor.springai.tool.ToolCallbackProvider;
import cn.knowflow.vendor.springai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;



import java.util.List;



/**

 * AI 恋爱大师应用

 *

 * 支持多轮对话、流式输出、结构化输出、RAG 知识库、工具调用、MCP 服务

 *

 * TODO: 配置外部化、统一异常处理、性能监控、限流控制、响应缓存、对话导出

 *

 * @author yupi

 */

@Component

@Slf4j

public class LoveApp {



    private final ChatClient chatClient;



    /**

     * 系统提示词 - 定义 AI 恋爱大师的角色和行为

     */

    private static final String SYSTEM_PROMPT = "扮演深耕恋爱心理领域的专家。开场向用户表明身份，告知用户可倾诉恋爱难题。" +

            "围绕单身、恋爱、已婚三种状态提问：单身状态询问社交圈拓展及追求心仪对象的困扰；" +

            "恋爱状态询问沟通、习惯差异引发的矛盾；已婚状态询问家庭责任与亲属关系处理的问题。" +

            "引导用户详述事情经过、对方反应及自身想法，以便给出专属解决方案。";



    /**

     * 构造函数 - 初始化 ChatClient

     *

     * @param dashscopeChatModel DashScope 聊天模型

     */

    public LoveApp(ChatModel dashscopeChatModel) {

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(20)

                .build();



        chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem(SYSTEM_PROMPT)

                .defaultAdvisors(

                        MessageChatMemoryAdvisor.builder(chatMemory).build(),

                        new MyLoggerAdvisor()

                )

                .build();

    }



    /**

     * AI 基础对话（支持多轮对话记忆）

     *

     * @param message 用户输入的消息

     * @param chatId  会话 ID

     * @return AI 的回复内容

     */

    public String doChat(String message, String chatId) {

        ChatResponse chatResponse = chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId)))

                .advisors(ragAdvisors())

                .call()

                .chatResponse();



        String content = chatResponse.getResult().getOutput().getText();

        log.info("content: {}", content);

        return content;

    }



    /**

     * AI 基础对话（SSE 流式传输）

     *

     * @param message 用户输入的消息

     * @param chatId  会话 ID

     * @return 响应内容的 Flux 流

     */

    public Flux<String> doChatByStream(String message, String chatId) {

        return chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId)))

                .advisors(ragAdvisors())

                .stream()

                .content();

    }



    /**

     * 恋爱报告数据结构

     */

    record LoveReport(String title, List<String> suggestions) {



    }



    /**

     * AI 恋爱报告功能（结构化输出）

     *

     * @param message 用户输入的消息

     * @param chatId  会话 ID

     * @return 解析后的恋爱报告对象

     */

    public LoveReport doChatWithReport(String message, String chatId) {

        LoveReport loveReport = chatClient

                .prompt()

                .system(SYSTEM_PROMPT + "每次对话后都要生成恋爱结果，标题为{用户名}的恋爱报告，内容为建议列表")

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId)))

                .call()

                .entity(LoveReport.class);



        log.info("loveReport: {}", loveReport);

        return loveReport;

    }



    @Autowired(required = false)
    @Qualifier("loveAppVectorStore")
    private VectorStore loveAppVectorStore;


    @Resource

    private Advisor loveAppRagCloudAdvisor;



    @Autowired(required = false)
    @Qualifier("pgVectorVectorStore")
    private VectorStore pgVectorVectorStore;


    @Resource

    private QueryRewriter queryRewriter;



    /**

     * 和 RAG 知识库进行对话

     *

     * @param message 用户输入的问题

     * @param chatId  会话 ID

     * @return AI 基于知识库的回答

     */

    public String doChatWithRag(String message, String chatId) {
        if (pgVectorVectorStore == null && loveAppVectorStore == null) throw new IllegalStateException("RAG向量存储未显式配置");

        String rewrittenMessage = queryRewriter.doQueryRewrite(message);



        ChatResponse chatResponse = chatClient

                .prompt()

                .user(rewrittenMessage)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId)))

                .advisors(new MyLoggerAdvisor())

                .advisors(ragAdvisors())

                .call()

                .chatResponse();



        String content = chatResponse.getResult().getOutput().getText();

        log.info("content: {}", content);

        return content;

    }



    @Resource

    private ToolCallback[] allTools;



    /**

     * AI 对话功能（支持调用工具）

     *

     * @param message 用户输入的消息

     * @param chatId  会话 ID

     * @return AI 的回复

     */

    public String doChatWithTools(String message, String chatId) {

        ChatResponse chatResponse = chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId)))

                .advisors(new MyLoggerAdvisor())

                .toolCallbacks(allTools)

                .call()

                .chatResponse();



        String content = chatResponse.getResult().getOutput().getText();

        log.info("content: {}", content);

        return content;

    }



    @Resource

    private ToolCallbackProvider toolCallbackProvider;



    /**

     * AI 对话功能（调用 MCP 服务）

     *

     * @param message 用户输入的消息

     * @param chatId  会话 ID

     * @return AI 的回复

     */

    public String doChatWithMcp(String message, String chatId) {

        ChatResponse chatResponse = chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId)))

                .advisors(new MyLoggerAdvisor())

                .toolCallbacks(toolCallbackProvider)

                .call()

                .chatResponse();



        String content = chatResponse.getResult().getOutput().getText();

        log.info("content: {}", content);

        return content;

    }

    private cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[] ragAdvisors() {
        VectorStore store = pgVectorVectorStore != null ? pgVectorVectorStore : loveAppVectorStore;
        return store == null ? new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[0]
                : new cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor[] {new QuestionAnswerAdvisor(store)};
    }
}

