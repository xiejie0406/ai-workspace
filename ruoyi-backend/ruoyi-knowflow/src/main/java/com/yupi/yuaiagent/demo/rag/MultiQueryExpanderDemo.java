package com.yupi.yuaiagent.demo.rag;



import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.rag.Query;

import cn.knowflow.vendor.springai.rag.preretrieval.query.expansion.MultiQueryExpander;

import org.springframework.stereotype.Component;



import java.util.List;



/**

 * 查询扩展器示例 - MultiQueryExpander

 * 【功能说明】

 * MultiQueryExpander 利用 LLM 的语义理解能力，将用户的原始查询

 * 改写为多个不同表述但语义相近的查询，然后并行检索，最后合并结果。

 * 【核心配置】

 * - chatClientBuilder: ChatClient 构建器，用于调用 LLM 生成查询变体

 * - numberOfQueries: 生成的查询变体数量，默认 3 个

 * 【使用示例】

 * 原始查询: "谁是程序员鱼皮啊？"

 * 扩展后可能生成:

 * - "程序员鱼皮是谁"

 * - "程序员鱼皮的个人介绍"

 * - "鱼皮程序员的背景信息"

 * @author yupi

 * @see cn.knowflow.vendor.springai.rag.preretrieval.query.expansion.MultiQueryExpander

 */

@Component

public class MultiQueryExpanderDemo {



    private final ChatClient.Builder chatClientBuilder;



    public MultiQueryExpanderDemo(ChatModel dashscopeChatModel) {

        this.chatClientBuilder = ChatClient.builder(dashscopeChatModel);

    }



    public List<Query> expand(String query) {

        MultiQueryExpander queryExpander = MultiQueryExpander.builder()

                .chatClientBuilder(chatClientBuilder)

                .numberOfQueries(3)

                .build();

        List<Query> queries = queryExpander.expand(new Query("谁是程序员鱼皮啊？"));

        return queries;

    }

}

