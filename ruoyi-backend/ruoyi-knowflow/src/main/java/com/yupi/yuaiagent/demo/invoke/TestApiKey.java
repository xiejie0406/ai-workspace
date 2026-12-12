package com.yupi.yuaiagent.demo.invoke;



/**

 * API Key 配置类

 *

 * 用于存放各种 AI 服务的 API Key，供 Demo 模块的调用示例使用。

 * 本类采用接口常量方式存储 API Key，仅适用于本地开发和演示环境。

 *

 * 【安全警告】

 * - 此文件包含敏感信息，必须加入 .gitignore，禁止提交到版本库

 * - 生产环境禁止使用此方式存储 API Key

 * - 请定期轮换 API Key，降低泄露风险

 * - 发现 Key 泄露应立即在控制台重新生成

 *

 * 【推荐的 API Key 管理方式】

 * 环境与推荐方式对应：

 * - 本地开发: 环境变量，示例 System.getenv("DASHSCOPE_API_KEY")

 * - 测试环境: Spring 配置文件，示例 spring.ai.dashscope.api-key=${API_KEY}

 * - 生产环境: 配置中心/密钥管理服务，如 Nacos、阿里云 KMS、HashiCorp Vault

 *

 * 【获取 API Key】

 * 1. 访问阿里云百炼控制台: https://dashscope.console.aliyun.com/

 * 2. 登录/注册阿里云账号

 * 3. 开通 DashScope 灵积模型服务

 * 4. 在「API-KEY 管理」页面创建 API Key

 * 5. 复制 API Key 到下方 API_KEY 常量中

 *

 */

public interface TestApiKey {



    /**

     * 阿里云 DashScope API Key

     *

     * <p>用于调用通义千问系列模型（qwen-turbo、qwen-plus、qwen-max 等）。</p>

     *

     * <p>Key 格式: {@code REDACTED_KNOWFLOW_SOURCE}</p>

     *

     * <p><strong>⚠️ 请将此处替换为你自己的 API Key！</strong></p>

     *

     * 【获取步骤】

     * 1. 登录阿里云百炼控制台: https://dashscope.console.aliyun.com/

     * 2. 进入「API-KEY 管理」页面

     * 3. 点击「创建新的 API-KEY」

     * 4. 复制生成的 Key 替换下方字符串

     *

     * 【注意事项】

     * - API Key 是敏感信息，请勿泄露

     * - 新用户有免费额度，具体见控制台

     * - 不同模型价格不同，qwen-turbo 最便宜

     */

    String API_KEY = System.getenv().getOrDefault("KNOWFLOW_AI_API_KEY", "");



    /*

     * 【扩展】如果需要支持多个 AI 服务，可添加更多常量：

     *

     * // OpenAI API Key（用于调用 GPT 系列模型）

     * String OPENAI_API_KEY = "REDACTED_KNOWFLOW_SOURCE";

     *

     * // Azure OpenAI 配置

     * String AZURE_API_KEY = "REDACTED_KNOWFLOW_SOURCE";

     * String AZURE_ENDPOINT = "https://xxx.openai.azure.com/";

     * String AZURE_DEPLOYMENT_NAME = "gpt-4";

     *

     * // 智谱 AI（GLM 系列模型）

     * String ZHIPU_API_KEY = "REDACTED_KNOWFLOW_SOURCE";

     *

     * // 百度文心一言

     * String BAIDU_API_KEY = "REDACTED_KNOWFLOW_SOURCE";

     * String BAIDU_SECRET_KEY = "REDACTED_KNOWFLOW_SOURCE";

     */



    /*

     * 【优化建议】改为 class 写法，支持更多功能：

     *

     * public final class TestApiKey {

     *

     *     public static final String API_KEY = "REDACTED_KNOWFLOW_SOURCE";

     *

     *     private TestApiKey() {

     *         throw new UnsupportedOperationException("工具类不允许实例化");

     *     }

     *

     *     // 从环境变量获取 API Key（推荐）

     *     public static String getApiKeyFromEnv() {

     *         String envKey = System.getenv("DASHSCOPE_API_KEY");

     *         return (envKey != null && !envKey.isEmpty()) ? envKey : API_KEY;

     *     }

     *

     *     // 检查 API Key 是否已正确配置

     *     public static boolean isApiKeyConfigured() {

     *         return API_KEY != null

     *             && !API_KEY.isEmpty()

     *             && !API_KEY.equals("修改为你的 API Key");

     *     }

     * }

     */

}

