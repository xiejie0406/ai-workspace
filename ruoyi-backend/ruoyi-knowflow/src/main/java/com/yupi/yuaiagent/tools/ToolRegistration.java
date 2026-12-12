package com.yupi.yuaiagent.tools;

import cn.knowflow.vendor.springai.support.ToolCallbacks;
import cn.knowflow.vendor.springai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * AI工具集中注册配置类
 *
 * 【功能说明】
 * - 集中管理和注册所有AI Agent可用的工具
 * - 通过Spring IoC容器管理工具实例的生命周期
 * - 支持按需启用/禁用特定工具（条件化加载）
 * - 将工具转换为Spring AI的ToolCallback格式
 *
 * 【注册的工具列表】
 * 工具名称                | 功能              | 风险等级
 * FileOperationTool      | 文件读写操作       | 中
 * WebSearchTool          | 百度网页搜索       | 低
 * WebScrapingTool        | 网页内容抓取       | 中
 * ResourceDownloadTool   | 资源文件下载       | 中
 * TerminalOperationTool  | 终端命令执行       | 高（默认禁用）
 * PDFGenerationTool      | PDF文档生成        | 低
 * BrowserOpenTool        | 打开浏览器         | 低
 * TerminateTool          | 任务终止信号       | 低
 *
 * 【配置说明】
 * - search-api.api-key：SearchAPI密钥，用于网页搜索功能
 * - tools.terminal.enabled：是否启用终端操作工具（默认false）
 *
 * 【优化点】相比原实现的改进：
 * - 工具实例注册为Spring Bean，支持依赖注入和单元测试
 * - 支持条件化加载，可根据配置启用/禁用特定工具
 * - 终端操作工具默认禁用，需显式启用（安全考虑）
 * - 网页搜索工具仅在配置了API Key时启用
 *
 * 【使用示例】
 * // 在其他组件中注入工具数组
 * @Autowired
 * private ToolCallback[] allTools;
 *
 * // 用于ChatClient配置
 * ChatClient.builder(chatModel)
 *     .defaultTools(allTools)
 *     .build();
 *
 * @author yupi
 * @since 1.0.0
 * @see cn.knowflow.vendor.springai.tool.ToolCallback
 * @see cn.knowflow.vendor.springai.support.ToolCallbacks
 */
@org.springframework.context.annotation.Lazy
@Configuration
public class ToolRegistration {

    /**
     * SearchAPI密钥
     *
     * 用于网页搜索功能，需要在application.yml中配置：
     * search-api:
     *   api-key: your-api-key-here
     *
     * 如果未配置，网页搜索工具将不会被注册。
     */
    @Value("${search-api.api-key:}")
    private String searchApiKey;

    /**
     * 是否启用终端操作工具
     *
     * 【安全考虑】终端操作工具具有较高的安全风险，
     * 默认禁用，需要在配置文件中显式启用：
     * tools:
     *   terminal:
     *     enabled: true
     *
     * 警告：启用此功能意味着AI Agent可以执行系统命令，
     * 仅应在受信任的环境中使用。
     */
    @Value("${tools.terminal.enabled:false}")
    private boolean terminalEnabled;

    /**
     * 文件操作工具Bean
     *
     * 提供文件读写功能，所有操作限制在指定目录内。
     *
     * @return FileOperationTool实例
     */
    @Bean
    public FileOperationTool fileOperationTool() {
        return new FileOperationTool();
    }

    /**
     * 网页搜索工具Bean
     *
     * 【条件化加载】仅当配置了search-api.api-key时才创建。
     *
     * 使用SearchAPI调用百度搜索引擎。
     *
     * @return WebSearchTool实例
     */
    /**
     * 网页抓取工具Bean
     *
     * 使用Jsoup抓取网页内容。
     *
     * @return WebScrapingTool实例
     */
    @Bean
    public WebScrapingTool webScrapingTool() {
        return new WebScrapingTool();
    }

    /**
     * 资源下载工具Bean
     *
     * 从URL下载资源文件到本地。
     *
     * @return ResourceDownloadTool实例
     */
    @Bean
    public ResourceDownloadTool resourceDownloadTool() {
        return new ResourceDownloadTool();
    }

    /**
     * 终端操作工具Bean
     *
     * 【条件化加载】仅当tools.terminal.enabled=true时才创建。
     *
     * ⚠️ 高风险工具，默认禁用。启用后可执行系统命令。
     *
     * @return TerminalOperationTool实例
     */
    @Bean
    @ConditionalOnProperty(name = "tools.terminal.enabled", havingValue = "true")
    public TerminalOperationTool terminalOperationTool() {
        return new TerminalOperationTool();
    }

    /**
     * PDF生成工具Bean
     *
     * 使用iText库生成PDF文档，支持中文。
     *
     * @return PDFGenerationTool实例
     */
    @Bean
    public PDFGenerationTool pdfGenerationTool() {
        return new PDFGenerationTool();
    }

    /**
     * 浏览器打开工具Bean
     *
     * 使用系统默认浏览器打开指定URL。
     *
     * @return BrowserOpenTool实例
     */
    @Bean
    public BrowserOpenTool browserOpenTool() {
        return new BrowserOpenTool();
    }

    /**
     * 任务终止工具Bean
     *
     * 用于AI Agent主动终止任务。
     *
     * @return TerminateTool实例
     */
    @Bean
    public TerminateTool terminateTool() {
        return new TerminateTool();
    }

    /**
     * 注册所有可用工具的回调数组
     *
     * 此Bean将被注入到Agent中，提供工具调用能力。
     * 根据配置动态组装可用的工具列表。
     *
     * 【工具加载逻辑】
     * 1. 始终加载：文件操作、网页抓取、资源下载、PDF生成、终止工具
     * 2. 条件加载：网页搜索（需要API Key）、终端操作（需要显式启用）
     *
     * 【优化点】改进原实现：
     * - 通过依赖注入获取工具实例，而非每次创建新实例
     * - 动态组装工具列表，支持条件化加载
     * - 清晰的工具启用日志（建议添加）
     *
     * @param fileOperationTool    文件操作工具
     * @param webScrapingTool      网页抓取工具
     * @param resourceDownloadTool 资源下载工具
     * @param pdfGenerationTool    PDF生成工具
     * @param terminateTool        终止工具
     * @return 工具回调数组，供ChatClient使用
     */
    @Bean
    public ToolCallback[] allTools(
            FileOperationTool fileOperationTool,
            WebScrapingTool webScrapingTool,
            ResourceDownloadTool resourceDownloadTool,
            PDFGenerationTool pdfGenerationTool,
            BrowserOpenTool browserOpenTool,
            TerminateTool terminateTool) {

        // 使用动态列表组装工具
        List<Object> tools = new ArrayList<>();

        if (!com.ruoyi.knowflow.KnowFlowToolGuard.isEnabled()) {
            return ToolCallbacks.from(new TerminateTool());
        }

        // 基础工具（显式启用后加载）
        tools.add(fileOperationTool);
        tools.add(webScrapingTool);
        tools.add(resourceDownloadTool);
        tools.add(pdfGenerationTool);
        tools.add(browserOpenTool);
        tools.add(terminateTool);

        // 【条件加载】网页搜索工具（需要API Key）
        if (searchApiKey != null && !searchApiKey.isBlank()) {
            tools.add(new WebSearchTool(searchApiKey));
            // 【优化建议】添加日志记录
            // log.info("WebSearchTool enabled with SearchAPI");
        }

        // 【条件加载】终端操作工具（需要显式启用）
        if (terminalEnabled) {
            tools.add(new TerminalOperationTool());
            // 【优化建议】添加警告日志
            // log.warn("TerminalOperationTool enabled - this is a high-risk tool!");
        }

        // 转换为ToolCallback数组
        return ToolCallbacks.from(tools.toArray());
    }
}
