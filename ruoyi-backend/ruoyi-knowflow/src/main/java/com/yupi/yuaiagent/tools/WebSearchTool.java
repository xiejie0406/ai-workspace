package com.yupi.yuaiagent.tools;



import cn.hutool.http.HttpRequest;

import cn.hutool.json.JSONArray;

import cn.hutool.json.JSONObject;

import cn.hutool.json.JSONUtil;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



import java.util.HashMap;

import java.util.Map;



/**

 * 网页搜索工具

 * 通过SearchAPI调用百度搜索引擎，返回结构化的搜索结果

 *

 * @author yupi

 */

public class WebSearchTool {



    /**

     * SearchAPI搜索接口地址

     */

    private static final String SEARCH_API_URL = "https://www.searchapi.io/api/v1/search";



    /**

     * 默认返回结果数量

     */

    private static final int DEFAULT_RESULT_COUNT = 5;



    /**

     * 最大返回结果数量

     */

    private static final int MAX_RESULT_COUNT = 10;



    /**

     * 请求超时时间（毫秒）

     */

    private static final int REQUEST_TIMEOUT = 15_000;



    /**

     * 搜索引擎类型

     */

    private static final String SEARCH_ENGINE = "baidu";



    /**

     * API密钥

     */

    private final String apiKey;



    /**

     * 构造函数

     *

     * @param apiKey SearchAPI的API密钥

     * @throws IllegalArgumentException 如果apiKey为空

     */

    public WebSearchTool(String apiKey) {

        if (apiKey == null || apiKey.isBlank()) {

            throw new IllegalArgumentException("SearchAPI key cannot be null or empty");

        }

        this.apiKey = apiKey;

    }



    /**

     * 执行百度搜索（使用默认结果数量）

     *

     * @param query 搜索关键词

     * @return 格式化的搜索结果字符串；失败返回错误信息

     */

    @Tool(description = "Search for information using Baidu search engine. Returns top 5 results with titles, URLs, and snippets.")

    public String searchWeb(

            @ToolParam(description = "Search query keyword (e.g., 'Java Spring Boot tutorial')") String query) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();

        return doSearch(query, DEFAULT_RESULT_COUNT);

    }



    /**

     * 执行百度搜索（可指定结果数量）

     *

     * @param query 搜索关键词

     * @param count 返回结果数量（1-10，超出范围会自动调整）

     * @return 格式化的搜索结果字符串；失败返回错误信息

     */

    @Tool(description = "Search Baidu with specified number of results (1-10).")

    public String searchWebWithCount(

            @ToolParam(description = "Search query keyword") String query,

            @ToolParam(description = "Number of results to return (1-10)") int count) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();

        // 限制结果数量在合理范围内

        int validCount = Math.min(Math.max(count, 1), MAX_RESULT_COUNT);

        return doSearch(query, validCount);

    }



    /**

     * 执行搜索的内部方法

     *

     * @param query 搜索关键词

     * @param count 返回结果数量

     * @return 格式化的搜索结果

     */

    private String doSearch(String query, int count) {

        if (query == null || query.isBlank()) {

            return "Error: Search query cannot be empty.";

        }



        // 构建请求参数

        Map<String, Object> paramMap = new HashMap<>();

        paramMap.put("q", query);

        paramMap.put("api_key", apiKey);

        paramMap.put("engine", SEARCH_ENGINE);



        try {

            String response = HttpRequest.get(SEARCH_API_URL)

                .form(paramMap)

                .timeout(REQUEST_TIMEOUT)

                .execute()

                .body();



            // 解析JSON响应

            JSONObject jsonObject = JSONUtil.parseObj(response);



            // 检查API错误响应

            if (jsonObject.containsKey("error")) {

                String errorMsg = jsonObject.getStr("error");

                return "Search API error: " + errorMsg;

            }



            // 提取 organic_results（自然搜索结果）

            JSONArray organicResults = jsonObject.getJSONArray("organic_results");



            if (organicResults == null || organicResults.isEmpty()) {

                return "No search results found for: " + query;

            }



            // 限制返回结果数量

            int resultCount = Math.min(count, organicResults.size());



            // 格式化输出

            StringBuilder result = new StringBuilder();

            result.append("Search results for: ").append(query).append("\n\n");



            for (int i = 0; i < resultCount; i++) {

                JSONObject item = organicResults.getJSONObject(i);

                result.append(formatSearchResult(i + 1, item));

            }



            return result.toString();



        } catch (Exception e) {

            return "Error searching Baidu: " + e.getMessage();

        }

    }



    /**

     * 格式化单条搜索结果

     *

     * @param index 结果序号（从1开始）

     * @param item  搜索结果JSON对象

     * @return 格式化的结果字符串

     */

    private String formatSearchResult(int index, JSONObject item) {

        StringBuilder sb = new StringBuilder();



        // 序号和标题

        String title = item.getStr("title", "No title");

        sb.append(index).append(". ").append(title).append("\n");



        // URL链接

        String link = item.getStr("link", "N/A");

        sb.append("   URL: ").append(link).append("\n");



        // 摘要内容（如果有）

        String snippet = item.getStr("snippet", "");

        if (!snippet.isEmpty()) {

            sb.append("   ").append(snippet).append("\n");

        }



        // 添加空行分隔

        sb.append("\n");



        return sb.toString();

    }

}

