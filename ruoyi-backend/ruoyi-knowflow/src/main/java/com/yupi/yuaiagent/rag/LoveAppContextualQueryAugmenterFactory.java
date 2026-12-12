package com.yupi.yuaiagent.rag;



import cn.knowflow.vendor.springai.chat.prompt.PromptTemplate;

import cn.knowflow.vendor.springai.rag.generation.augmentation.ContextualQueryAugmenter;



/**

 * 上下文查询增强器工厂

 * <p>

 * 功能说明：

 * 1. 创建 ContextualQueryAugmenter 实例，用于 RAG 生成阶段的查询增强

 * 2. 处理检索结果为空的情况，提供友好的降级回复

 * 3. 控制是否允许在无上下文时继续生成回复

 * <p>

 * 核心概念：

 * - ContextualQueryAugmenter：将检索到的文档内容整合到用户查询中

 * - 空上下文处理：当检索不到相关文档时的行为控制

 * - Prompt 模板：定制空结果时的回复内容

 * <p>

 * 工作流程：

 * 1. RAG 检索阶段：从向量存储检索相关文档

 * 2. 检索结果判断：

 *    - 有结果 → 将文档内容添加到查询上下文

 *    - 无结果 → 根据 allowEmptyContext 决定行为

 * 3. 生成阶段：使用增强后的查询调用 LLM 生成回复

 * <p>

 * 优化建议：

 * 1. 【Prompt 模板配置化】将空上下文回复模板提取到配置文件

 * 2. 【多语言支持】支持不同语言的空结果提示

 * 3. 【动态回复】根据用户查询类型动态生成不同的空结果回复

 * 4. 【相似问题推荐】空结果时推荐相关的热门问题

 * 5. 【分级降级】设置多级降级策略（严格匹配 → 模糊匹配 → 空结果）

 * 6. 【上下文模板】自定义文档上下文的整合方式

 *

 * @author yupi

 */

public class LoveAppContextualQueryAugmenterFactory {



    /**

     * 创建恋爱大师上下文查询增强器实例

     * <p>

     * 配置说明：

     * - allowEmptyContext=false：检索不到文档时不继续生成，直接返回空结果提示

     * - emptyContextPromptTemplate：空结果时的回复模板

     * <p>

     * 行为说明：

     * 当设置 allowEmptyContext=false 时：

     * - 如果检索到相关文档 → 正常整合上下文并生成回复

     * - 如果未检索到文档 → 使用 emptyContextPromptTemplate 作为回复

     * <p>

     * 当设置 allowEmptyContext=true 时（默认）：

     * - 即使未检索到文档，也会继续调用 LLM 生成回复

     * - 此时 LLM 仅依赖其内置知识回答，可能产生不准确的答案

     *

     * @return 配置完成的 ContextualQueryAugmenter 实例

     */

    public static ContextualQueryAugmenter createInstance() {

        // 定义检索结果为空时的回复模板

        // 使用 PromptTemplate 可以支持变量替换（如 {query}）

        // 当前使用固定文本，引导用户咨询相关领域问题

        // 优化建议：可添加变量如 {query}，提供更个性化的回复

        PromptTemplate emptyContextPromptTemplate = new PromptTemplate("""

                你应该输出下面的内容：

                抱歉，我只能回答恋爱相关的问题，别的没办法帮到您哦，

                有问题可以联系编程导航客服 https://codefather.cn

                """);



        // 构建上下文查询增强器

        return ContextualQueryAugmenter.builder()

                // 不允许空上下文：检索不到文档时使用空结果模板回复

                // 设为 false 可以避免 LLM 在无知识库支撑时产生幻觉

                .allowEmptyContext(false)

                // 设置空上下文时的回复模板

                .emptyContextPromptTemplate(emptyContextPromptTemplate)

                // 优化建议：自定义上下文整合模板

                // .contextTemplate(new PromptTemplate("参考以下知识回答问题：\n{context}"))

                .build();

    }



    /**

     * 【优化建议】创建可配置的增强器

     *

     * 示例实现：

     * public static ContextualQueryAugmenter createInstance(

     *         boolean allowEmptyContext,

     *         String emptyContextMessage) {

     *     PromptTemplate template = new PromptTemplate(emptyContextMessage);

     *     return ContextualQueryAugmenter.builder()

     *             .allowEmptyContext(allowEmptyContext)

     *             .emptyContextPromptTemplate(template)

     *             .build();

     * }

     *

     * 【优化建议】添加相似问题推荐功能

     *

     * 当检索结果为空时，可以返回热门问题列表：

     * PromptTemplate emptyTemplate = new PromptTemplate("""

     *     抱歉，没有找到相关答案。您可以尝试以下问题：

     *     1. 如何追求喜欢的人？

     *     2. 恋爱中如何沟通？

     *     3. 如何处理婚姻矛盾？

     *     """);

     */

}

