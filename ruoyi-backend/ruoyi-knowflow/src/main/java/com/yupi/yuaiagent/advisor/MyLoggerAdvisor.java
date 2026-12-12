package com.yupi.yuaiagent.advisor;



import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClientMessageAggregator;

import cn.knowflow.vendor.springai.chat.client.ChatClientRequest;

import cn.knowflow.vendor.springai.chat.client.ChatClientResponse;

import cn.knowflow.vendor.springai.chat.client.advisor.api.CallAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.CallAdvisorChain;

import cn.knowflow.vendor.springai.chat.client.advisor.api.StreamAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.StreamAdvisorChain;

import reactor.core.publisher.Flux;



/**

 * 自定义日志 Advisor - 在 AI 请求前后记录日志，用于调试和监控

 *

 * TODO: 日志级别配置化，生产环境建议使用 DEBUG 级别

 * TODO: 对长响应内容进行截断显示

 * TODO: 敏感信息脱敏处理

 * TODO: 记录请求耗时、Token 消耗等指标

 *

 * @author yupi

 * @see CallAdvisor

 * @see StreamAdvisor

 */

@Slf4j

public class MyLoggerAdvisor implements CallAdvisor, StreamAdvisor {



    private static final int MAX_RESPONSE_LENGTH = 500;



    @Override

    public String getName() {

        return this.getClass().getSimpleName();

    }



    @Override

    public int getOrder() {

        return 0;

    }



    private ChatClientRequest before(ChatClientRequest request) {

        log.info("AI Request: {}", request.prompt());

        return request;

    }



    private void observeAfter(ChatClientResponse chatClientResponse) {

        String text = chatClientResponse.chatResponse().getResult().getOutput().getText();



        if (text != null && text.length() > MAX_RESPONSE_LENGTH) {

            log.info("AI Response (truncated): {}...[total {} chars]",

                    text.substring(0, MAX_RESPONSE_LENGTH), text.length());

        } else {

            log.info("AI Response: {}", text);

        }

    }



    @Override

    public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain chain) {

        chatClientRequest = before(chatClientRequest);



        long startTime = System.currentTimeMillis();



        ChatClientResponse chatClientResponse = chain.nextCall(chatClientRequest);



        long duration = System.currentTimeMillis() - startTime;

        log.debug("AI Request completed in {} ms", duration);



        observeAfter(chatClientResponse);



        return chatClientResponse;

    }



    @Override

    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain chain) {

        chatClientRequest = before(chatClientRequest);



        Flux<ChatClientResponse> chatClientResponseFlux = chain.nextStream(chatClientRequest);



        return new ChatClientMessageAggregator()

                .aggregateChatClientResponse(chatClientResponseFlux, this::observeAfter);

    }

}

