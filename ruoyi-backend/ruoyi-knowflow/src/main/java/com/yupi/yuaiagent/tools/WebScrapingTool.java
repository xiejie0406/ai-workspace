package com.yupi.yuaiagent.tools;



import org.jsoup.Jsoup;

import org.jsoup.nodes.Document;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



import java.util.Set;



/**

 * 网页抓取工具，使用Jsoup抓取网页内容并提取文本

 *

 * @author yupi

 */

public class WebScrapingTool {



    /** 连接超时时间（毫秒）*/

    private static final int CONNECT_TIMEOUT = 10_000;



    /** 读取超时时间（毫秒）*/

    private static final int READ_TIMEOUT = 30_000;



    /** 最大返回内容长度（字符数）*/

    private static final int MAX_CONTENT_LENGTH = 50_000;



    /** 最大Body大小（字节），防止下载超大页面 */

    private static final int MAX_BODY_SIZE = 2 * 1024 * 1024; // 2MB



    /** 模拟浏览器的User-Agent，提高请求成功率 */

    private static final String USER_AGENT =

        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +

        "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";



    /** 禁止访问的内网地址前缀（防SSRF攻击）*/

    private static final Set<String> BLOCKED_HOST_PREFIXES = Set.of(

        "localhost",

        "127.0.0.1",

        "0.0.0.0",

        "10.",

        "172.16.", "172.17.", "172.18.", "172.19.",

        "172.20.", "172.21.", "172.22.", "172.23.",

        "172.24.", "172.25.", "172.26.", "172.27.",

        "172.28.", "172.29.", "172.30.", "172.31.",

        "192.168."

    );



    /**

     * 抓取网页内容并提取纯文本

     *

     * @param url 要抓取的网页URL（仅支持HTTP/HTTPS）

     * @return 网页标题和正文文本内容；失败返回错误信息

     */

    @Tool(description = "Scrape and extract text content from a web page. Returns page title and main text content.")

    public String scrapeWebPage(

            @ToolParam(description = "URL of the web page to scrape (HTTP/HTTPS only)") String url) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        // 验证URL安全性

        String error = validateUrl(url);

        if (error != null) {

            return error;

        }



        try {

            // 使用Jsoup连接并获取页面

            Document document = Jsoup.connect(url)

                .userAgent(USER_AGENT)

                .timeout(CONNECT_TIMEOUT)

                .maxBodySize(MAX_BODY_SIZE)

                .followRedirects(true)

                .get();



            String title = document.title();



            // 移除非正文内容元素

            document.select("script, style, nav, header, footer, aside, iframe, noscript").remove();



            String text = document.body() != null ? document.body().text() : "";



            // 限制返回内容长度

            if (text.length() > MAX_CONTENT_LENGTH) {

                text = text.substring(0, MAX_CONTENT_LENGTH) + "\n... [Content truncated due to size limit]";

            }



            StringBuilder result = new StringBuilder();

            result.append("Title: ").append(title).append("\n\n");

            result.append("Content:\n").append(text);



            return result.toString();



        } catch (Exception e) {

            return "Error scraping web page: " + e.getMessage();

        }

    }



    /**

     * 抓取网页HTML（保留结构）

     *

     * @param url 要抓取的网页URL

     * @return 网页HTML内容；失败返回错误信息

     */

    @Tool(description = "Scrape raw HTML from a web page. Use scrapeWebPage for text content.")

    public String scrapeWebPageHtml(

            @ToolParam(description = "URL of the web page to get HTML from") String url) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        // 验证URL安全性

        String error = validateUrl(url);

        if (error != null) {

            return error;

        }



        try {

            Document document = Jsoup.connect(url)

                .userAgent(USER_AGENT)

                .timeout(CONNECT_TIMEOUT)

                .maxBodySize(MAX_BODY_SIZE)

                .followRedirects(true)

                .get();



            String html = document.html();



            // 限制返回内容长度

            if (html.length() > MAX_CONTENT_LENGTH) {

                html = html.substring(0, MAX_CONTENT_LENGTH) + "\n... [HTML truncated due to size limit]";

            }



            return html;



        } catch (Exception e) {

            return "Error scraping web page: " + e.getMessage();

        }

    }



    /**

     * 验证URL安全性，防止SSRF攻击和非法协议访问

     *

     * @param url 待验证的URL

     * @return null表示验证通过；否则返回错误信息

     */

    private String validateUrl(String url) {

        if (url == null || url.isBlank()) {

            return "Error: URL cannot be empty.";

        }



        String lowerUrl = url.toLowerCase();



        // 只允许HTTP/HTTPS协议

        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {

            return "Error: Only HTTP and HTTPS URLs are allowed.";

        }



        // 检查是否为内网地址（防SSRF）

        for (String blockedPrefix : BLOCKED_HOST_PREFIXES) {

            if (lowerUrl.contains("://" + blockedPrefix) ||

                lowerUrl.contains("://" + blockedPrefix + ":") ||

                lowerUrl.contains("://" + blockedPrefix + "/")) {

                return "Error: Access to internal network addresses is not allowed for security reasons.";

            }

        }



        return null;

    }

}

