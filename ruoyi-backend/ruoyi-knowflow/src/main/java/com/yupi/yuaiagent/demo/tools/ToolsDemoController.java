package com.yupi.yuaiagent.demo.tools;



import com.yupi.yuaiagent.tools.*;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.Parameter;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.web.bind.annotation.*;



import java.util.HashMap;

import java.util.Map;



/**

 * AI 工具学习示例控制器

 *

 * 将原 test 目录下的工具测试改写为 HTTP 接口方式：

 * - WebSearchToolTest.java

 * - FileOperationToolTest.java

 * - PDFGenerationToolTest.java

 * - WebScrapingToolTest.java

 * - ResourceDownloadToolTest.java

 * - TerminalOperationToolTest.java

 *

 * 【工具说明】

 * 这些工具是 AI 可以调用的能力扩展，通过 Function Calling 机制实现：

 * 1. AI 分析用户需求，决定调用哪个工具

 * 2. AI 生成工具参数

 * 3. 执行工具并获取结果

 * 4. AI 基于结果生成回答

 *

 * @author yupi

 */

@Slf4j

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController

@RequestMapping("/knowflow/demo/tools")

@Tag(name = "AI 工具示例", description = "各种 AI 工具能力演示")

public class ToolsDemoController {



    @Value("${search-api.api-key:}")

    private String searchApiKey;



    // ==================== 1. 联网搜索工具 ====================



    /**

     * 联网搜索测试

     *

     * 原测试代码：WebSearchToolTest.searchWeb()

     *

     * 功能：使用 SearchAPI 进行网页搜索

     */

    @Operation(summary = "联网搜索", description = "使用 SearchAPI 进行网页搜索")

    @GetMapping("/search/web")

    public Map<String, Object> testWebSearch(

            @Parameter(description = "搜索关键词", example = "程序员鱼皮编程导航")

            @RequestParam(defaultValue = "程序员鱼皮编程导航") String query) {



        Map<String, Object> result = new HashMap<>();



        try {

            WebSearchTool webSearchTool = new WebSearchTool(searchApiKey);

            String searchResult = webSearchTool.searchWeb(query);



            result.put("success", true);

            result.put("query", query);

            result.put("result", searchResult);



            log.info("联网搜索成功: {}", query);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("联网搜索失败", e);

        }



        return result;

    }



    // ==================== 2. 文件操作工具 ====================



    /**

     * 文件读取测试

     *

     * 原测试代码：FileOperationToolTest.readFile()

     */

    @Operation(summary = "读取文件", description = "读取指定文件的内容")

    @GetMapping("/file/read")

    public Map<String, Object> testFileRead(

            @Parameter(description = "文件名", example = "test.txt")

            @RequestParam(defaultValue = "test.txt") String fileName) {



        Map<String, Object> result = new HashMap<>();



        try {

            FileOperationTool tool = new FileOperationTool();

            String content = tool.readFile(fileName);



            result.put("success", true);

            result.put("fileName", fileName);

            result.put("content", content);



            log.info("文件读取成功: {}", fileName);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("文件读取失败", e);

        }



        return result;

    }



    /**

     * 文件写入测试

     *

     * 原测试代码：FileOperationToolTest.writeFile()

     */

    @Operation(summary = "写入文件", description = "将内容写入指定文件")

    @PostMapping("/file/write")

    public Map<String, Object> testFileWrite(

            @Parameter(description = "文件名", example = "test.txt")

            @RequestParam(defaultValue = "test.txt") String fileName,

            @Parameter(description = "文件内容", example = "Hello, AI!")

            @RequestParam(defaultValue = "Hello, AI!") String content) {



        Map<String, Object> result = new HashMap<>();



        try {

            FileOperationTool tool = new FileOperationTool();

            String writeResult = tool.writeFile(fileName, content);



            result.put("success", true);

            result.put("fileName", fileName);

            result.put("result", writeResult);



            log.info("文件写入成功: {}", fileName);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("文件写入失败", e);

        }



        return result;

    }



    // ==================== 3. PDF 生成工具 ====================



    /**

     * PDF 生成测试

     *

     * 原测试代码：PDFGenerationToolTest

     */

    @Operation(summary = "生成 PDF", description = "将内容生成为 PDF 文件")

    @PostMapping("/pdf/generate")

    public Map<String, Object> testPdfGenerate(

            @Parameter(description = "文件名", example = "约会计划.pdf")

            @RequestParam(defaultValue = "约会计划.pdf") String fileName,

            @Parameter(description = "PDF 内容", example = "# 约会计划\n\n## 地点\n浪漫餐厅\n\n## 时间\n晚上7点")

            @RequestParam(defaultValue = "# 约会计划\n\n## 地点\n浪漫餐厅\n\n## 时间\n晚上7点") String content) {



        Map<String, Object> result = new HashMap<>();



        try {

            PDFGenerationTool tool = new PDFGenerationTool();

            String pdfResult = tool.generatePDF(fileName, content);



            result.put("success", true);

            result.put("fileName", fileName);

            result.put("result", pdfResult);



            log.info("PDF 生成成功: {}", fileName);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("PDF 生成失败", e);

        }



        return result;

    }



    // ==================== 4. 网页抓取工具 ====================



    /**

     * 网页抓取测试

     *

     * 原测试代码：WebScrapingToolTest

     */

    @Operation(summary = "抓取网页", description = "抓取指定网页的内容")

    @GetMapping("/scrape/web")

    public Map<String, Object> testWebScrape(

            @Parameter(description = "网页URL", example = "https://www.codefather.cn")

            @RequestParam(defaultValue = "https://www.codefather.cn") String url) {



        Map<String, Object> result = new HashMap<>();



        try {

            WebScrapingTool tool = new WebScrapingTool();

            String content = tool.scrapeWebPage(url);



            result.put("success", true);

            result.put("url", url);

            result.put("content", content.length() > 1000 ? content.substring(0, 1000) + "..." : content);



            log.info("网页抓取成功: {}", url);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("网页抓取失败", e);

        }



        return result;

    }



    // ==================== 5. 资源下载工具 ====================



    /**

     * 资源下载测试

     *

     * 原测试代码：ResourceDownloadToolTest

     */

    @Operation(summary = "下载资源", description = "下载指定 URL 的资源")

    @PostMapping("/download")

    public Map<String, Object> testDownload(

            @Parameter(description = "资源URL", example = "https://www.codefather.cn/logo.png")

            @RequestParam String url,

            @Parameter(description = "保存文件名", example = "logo.png")

            @RequestParam(defaultValue = "downloaded_file") String fileName) {



        Map<String, Object> result = new HashMap<>();



        try {

            ResourceDownloadTool tool = new ResourceDownloadTool();

            String downloadResult = tool.downloadResource(url, fileName);



            result.put("success", true);

            result.put("url", url);

            result.put("fileName", fileName);

            result.put("result", downloadResult);



            log.info("资源下载成功: {} -> {}", url, fileName);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("资源下载失败", e);

        }



        return result;

    }



    // ==================== 6. 终端操作工具 ====================



    /**

     * 终端命令执行测试

     *

     * 原测试代码：TerminalOperationToolTest

     *

     * 注意：此接口有安全风险，生产环境请禁用或添加鉴权

     */

    @Operation(summary = "执行终端命令", description = "执行终端命令（仅限测试环境）")

    @PostMapping("/terminal/exec")

    public Map<String, Object> testTerminalExec(

            @Parameter(description = "命令", example = "echo Hello World")

            @RequestParam(defaultValue = "echo Hello World") String command) {



        Map<String, Object> result = new HashMap<>();



        try {

            TerminalOperationTool tool = new TerminalOperationTool();

            String execResult = tool.executeTerminalCommand(command);



            result.put("success", true);

            result.put("command", command);

            result.put("output", execResult);



            log.info("终端命令执行成功: {}", command);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("终端命令执行失败", e);

        }



        return result;

    }



    // ==================== 7. 工具列表 ====================



    /**

     * 获取所有可用工具

     */

    @Operation(summary = "工具列表", description = "获取所有可用的 AI 工具")

    @GetMapping("/list")

    public Map<String, Object> listTools() {

        Map<String, Object> result = new HashMap<>();



        result.put("tools", new String[]{

                "WebSearchTool - 联网搜索",

                "FileOperationTool - 文件读写",

                "PDFGenerationTool - PDF 生成",

                "WebScrapingTool - 网页抓取",

                "ResourceDownloadTool - 资源下载",

                "TerminalOperationTool - 终端命令执行"

        });



        result.put("description", "这些工具通过 Function Calling 机制提供给 AI 使用");



        return result;

    }

}

