package com.yupi.yuaiagent.tools;

import lombok.extern.slf4j.Slf4j;
import cn.knowflow.vendor.springai.tool.annotation.Tool;
import cn.knowflow.vendor.springai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.net.URI;

/**
 * 浏览器打开工具
 *
 * 使用系统默认浏览器打开指定 URL。
 * 支持 Windows、Mac、Linux 系统。
 *
 * @author yupi
 */
@Slf4j
@Component
public class BrowserOpenTool {

    /**
     * 打开浏览器访问指定 URL
     *
     * @param url 要打开的网址（例如：https://www.baidu.com）
     * @return 操作结果描述
     */
    @Tool(description = "Open the system default browser to visit a specified URL. Supports http and https URLs.")
    public String openBrowser(
            @ToolParam(description = "The URL to open in browser (e.g., https://www.baidu.com, https://www.google.com)") String url) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();
        if (url == null || url.isBlank()) {
            return "Error: URL cannot be empty.";
        }

        // 自动补全协议
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        try {
            URI uri = URI.create(url);

            // 检查 Desktop 是否支持浏览器操作
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri);
                String result = "Successfully opened browser with URL: " + url;
                log.info(result);
                return result;
            } else {
                // 降级方案：使用 Runtime 执行系统命令
                String os = System.getProperty("os.name").toLowerCase();
                if (os.contains("win")) {
                    Runtime.getRuntime().exec("rundll32 url.dll,FileProtocolHandler " + url);
                } else if (os.contains("mac")) {
                    Runtime.getRuntime().exec("open " + url);
                } else {
                    Runtime.getRuntime().exec("xdg-open " + url);
                }
                String result = "Successfully opened browser (fallback mode) with URL: " + url;
                log.info(result);
                return result;
            }
        } catch (Exception e) {
            String error = "Failed to open browser: " + e.getMessage();
            log.error(error, e);
            return error;
        }
    }

    /**
     * 打开浏览器并搜索指定关键词
     *
     * @param query 搜索关键词
     * @return 操作结果描述
     */
    @Tool(description = "Open browser and search for a query using Baidu search engine.")
    public String searchInBrowser(
            @ToolParam(description = "The search query keyword (e.g., 'Spring Boot tutorial')") String query) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();
        if (query == null || query.isBlank()) {
            return "Error: Search query cannot be empty.";
        }

        // 使用百度搜索引擎
        String searchUrl = "https://www.baidu.com/s?wd=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);
        return openBrowser(searchUrl);
    }
}
