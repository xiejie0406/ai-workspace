package com.yupi.yuaiagent.advisor;



import cn.knowflow.vendor.springai.chat.client.ChatClientRequest;

import cn.knowflow.vendor.springai.chat.client.ChatClientResponse;

import cn.knowflow.vendor.springai.chat.client.advisor.api.CallAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.CallAdvisorChain;

import cn.knowflow.vendor.springai.chat.client.advisor.api.StreamAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.StreamAdvisorChain;

import cn.knowflow.vendor.springai.chat.prompt.Prompt;

import reactor.core.publisher.Flux;



/**

 * Re-Reading (Re2) Advisor - 重读提示词增强器

 *

 * 通过让 AI 模型"重新阅读"用户问题,提高大型语言模型的推理能力。

 * 核心思想:让模型在回答前再次阅读问题,减少理解偏差,提高回答准确性。

 *

 * TODO: 根据用户输入语言动态选择提示词模板

 * TODO: 对简短问题可跳过 Re2,节省 Token

 * TODO: 支持配置自定义的重读提示词模板

 * TODO: 可添加 A/B 测试开关,对比有无 Re2 的效果差异

 *

 * @author yupi

 * @see CallAdvisor

 * @see StreamAdvisor

 * @see <a href="https://arxiv.org/abs/2309.06275">Re-Reading Improves Reasoning in Language Models</a>

 */

public class ReReadingAdvisor implements CallAdvisor, StreamAdvisor {



    /**

     * Re2 提示词模板

     * 使用英文是因为大多数 LLM 对英文指令的理解更好

     */

    private static final String RE2_TEMPLATE = """

            %s

            Read the question again: %s

            """;



    /**

     * 启用 Re2 的最小问题长度

     */

    private static final int MIN_QUESTION_LENGTH = 0;



    /**

     * 请求前处理:改写用户 Prompt,添加重读指令

     *

     * @param chatClientRequest 原始请求对象

     * @return 改写后的请求对象

     */

    private ChatClientRequest before(ChatClientRequest chatClientRequest) {

        // 提取原始用户输入

        String userText = chatClientRequest.prompt().getUserMessage().getText();



        // 将原始问题保存到上下文(便于追溯和调试)

        chatClientRequest.context().put("re2_input_query", userText);



        // 构造新的用户提示词:在原始问题后添加重读指令

        String newUserText = RE2_TEMPLATE.formatted(userText, userText);



        // 使用 augmentUserMessage 方法创建新的 Prompt

        // 该方法会保留原有的系统提示词、聊天选项等设置,仅替换用户消息内容

        Prompt newPrompt = chatClientRequest.prompt().augmentUserMessage(newUserText);



        // 创建并返回新的请求对象(保留原有上下文)

        return new ChatClientRequest(newPrompt, chatClientRequest.context());

    }



    /**

     * 拦截同步调用

     *

     * @param chatClientRequest 原始请求

     * @param chain             Advisor 链

     * @return AI 响应

     */

    @Override

    public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain chain) {

        return chain.nextCall(this.before(chatClientRequest));

    }



    /**

     * 拦截流式调用

     *

     * @param chatClientRequest 原始请求

     * @param chain             Advisor 链

     * @return 响应流

     */

    @Override

    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain chain) {

        return chain.nextStream(this.before(chatClientRequest));

    }



    /**

     * 获取执行顺序

     *

     * Re2 Advisor 的 order 值会影响日志记录的内容:

     * - order 大于 LoggerAdvisor.order: 日志会记录改写后的 Prompt

     * - order 小于 LoggerAdvisor.order: 日志会记录原始 Prompt

     *

     * @return 执行顺序值

     */

    @Override

    public int getOrder() {

        return 0;

    }



    /**

     * 获取 Advisor 名称

     *

     * @return 类的简单名称

     */

    @Override

    public String getName() {

        return this.getClass().getSimpleName();

    }

}

