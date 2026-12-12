package com.yupi.yuaiagent.demo.agent;



import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.Parameter;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.MediaType;

import org.springframework.web.bind.annotation.*;

import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Flux;



/**

 * YuManus 智能体学习示例控制器

 *

 * 将原 test 目录下的 YuManusTest.java 改写为 HTTP 接口方式

 * 便于通过 Swagger UI 或浏览器直接测试

 *

 * 原测试文件位置：src/test/java/com/yupi/yuaiagent/agent/YuManusTest.java

 *

 * 【YuManus 智能体说明】

 * YuManus 是基于 ReAct 模式的自主规划智能体，具备：

 * - 自主任务规划

 * - 多工具调用（网页搜索、文件操作、PDF 生成等）

 * - 多步推理

 * - 自我纠错

 *

 * @author yupi

 */

@Slf4j

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController

@RequestMapping("/knowflow/demo/agent")

@Tag(name = "YuManus 智能体示例", description = "超级智能体功能演示")

public class YuManusDemoController {



    private static final String BASE_URL = "http://localhost:8123/api";



    // ==================== 智能体任务示例 ====================



    /**

     * 约会计划生成任务

     *

     * 原测试代码：YuManusTest.run()

     *

     * 演示 YuManus 智能体的完整任务执行流程：

     * 1. 理解用户需求（约会地点 + 计划 + PDF）

     * 2. 网页搜索约会地点

     * 3. 搜索相关图片

     * 4. 生成 PDF 报告

     */

    @Operation(summary = "约会计划生成", description = "演示智能体完整任务：搜索地点 → 搜索图片 → 生成 PDF")

    @GetMapping(value = "/plan/date", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> testDatePlan(

            @Parameter(description = "地点", example = "上海静安区")

            @RequestParam(defaultValue = "上海静安区") String location) {



        String message = """

                我的另一半居住在%s，请帮我找到 5 公里内合适的约会地点，

                并结合一些网络图片，制定一份详细的约会计划，

                并以 PDF 格式输出""".formatted(location);



        log.info("约会计划生成任务: {}", message);



        return callManusStream(message);

    }



    /**

     * 新闻搜索任务

     *

     * 演示简单的联网搜索任务

     */

    @Operation(summary = "新闻搜索", description = "搜索今日科技新闻")

    @GetMapping(value = "/search/news", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> testSearchNews(

            @Parameter(description = "搜索主题", example = "今天的科技新闻")

            @RequestParam(defaultValue = "今天的科技新闻") String topic) {



        String message = "帮我搜索 " + topic;

        log.info("新闻搜索任务: {}", message);

        return callManusStream(message);

    }



    /**

     * 文件生成任务

     *

     * 演示文件操作能力

     */

    @Operation(summary = "文件生成", description = "生成指定内容的文件")

    @GetMapping(value = "/file/create", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> testFileCreate(

            @Parameter(description = "文件描述", example = "生成一份恋爱技巧总结文档")

            @RequestParam(defaultValue = "生成一份恋爱技巧总结文档") String description) {



        log.info("文件生成任务: {}", description);

        return callManusStream(description);

    }



    /**

     * 自定义任务

     *

     * 允许用户输入任意任务

     */

    @Operation(summary = "自定义任务", description = "发送自定义任务给智能体")

    @GetMapping(value = "/custom", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> testCustomTask(

            @Parameter(description = "任务描述", required = true,

                    example = "帮我搜索一些适合程序员的表白方式，并生成一份 PDF 报告")

            @RequestParam String message) {



        log.info("自定义任务: {}", message);

        return callManusStream(message);

    }



    // ==================== 私有辅助方法 ====================



    /**

     * 调用 YuManus 流式接口

     */

    private Flux<String> callManusStream(String message) {

        WebClient webClient = WebClient.create(BASE_URL);



        return webClient.get()

                .uri(uriBuilder -> uriBuilder

                        .path("/ai/manus/chat")

                        .queryParam("message", message)

                        .build())

                .retrieve()

                .bodyToFlux(String.class)

                .doOnError(e -> log.error("调用 YuManus 失败", e));

    }

}

