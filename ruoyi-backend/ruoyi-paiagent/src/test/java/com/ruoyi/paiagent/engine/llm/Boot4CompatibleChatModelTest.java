package com.ruoyi.paiagent.engine.llm;

import com.alibaba.fastjson2.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.function.FunctionCallback;
import static org.junit.jupiter.api.Assertions.*;

class Boot4CompatibleChatModelTest {
    private FunctionCallback tool(AtomicInteger invocations) {
        return new FunctionCallback() {
            public String getName(){return "lookup";}
            public String getDescription(){return "test lookup";}
            public String getInputTypeSchema(){return "{\"type\":\"object\"}";}
            public String call(String arguments){assertEquals("中",JSON.parseObject(arguments).getString("q"));invocations.incrementAndGet();return "known";}
        };
    }
    @Test void callCarriesToolIdsAndRuntimeOptionsThenReturnsUsage() throws Exception {
        AtomicInteger requests=new AtomicInteger(),invocations=new AtomicInteger();
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/chat",exchange -> {
            JSONObject request=JSON.parseObject(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
            assertEquals("override",request.getString("model"));assertEquals(23,request.getIntValue("max_tokens"));
            int round=requests.incrementAndGet();String body;
            if(round==1) {
                assertEquals("lookup",request.getJSONArray("tools").getJSONObject(0).getJSONObject("function").getString("name"));
                body="{\"choices\":[{\"message\":{\"role\":\"assistant\",\"tool_calls\":[{\"id\":\"call1\",\"type\":\"function\",\"function\":{\"name\":\"lookup\",\"arguments\":\"{\\\"q\\\":\\\"中\\\"}\"}}]},\"finish_reason\":\"tool_calls\"}]}";
            } else {
                var messages=request.getJSONArray("messages");var last=messages.getJSONObject(messages.size()-1);
                assertEquals("call1",last.getString("tool_call_id"));assertEquals("known",last.getString("content"));
                body="{\"id\":\"done\",\"usage\":{\"prompt_tokens\":2,\"completion_tokens\":3,\"total_tokens\":5},\"choices\":[{\"message\":{\"content\":\"完成\"},\"finish_reason\":\"stop\"}]}";
            }
            byte[] bytes=body.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().add("Content-Type","text/plain");
            exchange.sendResponseHeaders(200,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();
        });server.start();
        try {
            var model=new Boot4CompatibleChatModel("http://127.0.0.1:"+server.getAddress().getPort()+"/chat","fixture-key","default",0.7,List.of(tool(invocations)));
            var result=model.call(new Prompt("问题",ChatOptions.builder().model("override").maxTokens(23).build()));
            assertEquals("完成",result.getResult().getOutput().getContent());assertEquals(5L,result.getMetadata().getUsage().getTotalTokens());
            assertEquals("stop",result.getResult().getMetadata().getFinishReason());assertEquals(2,requests.get());assertEquals(1,invocations.get());
        } finally {server.stop(0);}
    }
    @Test void streamAccumulatesFragmentedToolArgumentsThenContinuesText() throws Exception {
        AtomicInteger requests=new AtomicInteger(),invocations=new AtomicInteger();
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/chat",exchange -> {
            JSONObject request=JSON.parseObject(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));assertTrue(request.getBooleanValue("stream"));
            String body;
            if(requests.incrementAndGet()==1) {
                body="data: {\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"call1\",\"function\":{\"name\":\"lookup\",\"arguments\":\"{\\\"q\\\":\"}}]}}]}\n\n"
                    +"data: {\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":{\"arguments\":\"\\\"中\\\"}\"}}]},\"finish_reason\":\"tool_calls\"}]}\n\ndata: [DONE]\n\n";
            } else {
                var messages=request.getJSONArray("messages");assertEquals("call1",messages.getJSONObject(messages.size()-1).getString("tool_call_id"));
                body="data: {\"choices\":[{\"delta\":{\"content\":\"你\"}}]}\n\ndata: {\"choices\":[{\"delta\":{\"content\":\"好\"},\"finish_reason\":\"stop\"}]}\n\ndata: [DONE]\n\n";
            }
            byte[] bytes=body.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().add("Content-Type","text/event-stream");exchange.sendResponseHeaders(200,0);
            for(byte value:bytes)exchange.getResponseBody().write(value);exchange.close();
        });server.start();
        try {
            var model=new Boot4CompatibleChatModel("http://127.0.0.1:"+server.getAddress().getPort()+"/chat","fixture-key","test",0.7,List.of(tool(invocations)));
            String text=model.stream(new Prompt("问题")).map(r -> r.getResult().getOutput().getContent()).collectList().block().stream().reduce("",String::concat);
            assertEquals("你好",text);assertEquals(2,requests.get());assertEquals(1,invocations.get());
        } finally {server.stop(0);}
    }
    @Test void truncatedStreamCannotSucceed() throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/chat",exchange -> {
            byte[] bytes="data: {\"choices\":[{\"delta\":{\"content\":\"partial\"}}]}\n\n".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type","text/event-stream");exchange.sendResponseHeaders(200,bytes.length);
            exchange.getResponseBody().write(bytes);exchange.close();
        });server.start();
        try {
            var model=new Boot4CompatibleChatModel("http://127.0.0.1:"+server.getAddress().getPort()+"/chat","fixture-key","test",0.7,List.of());
            assertThrows(IllegalStateException.class,() -> model.stream(new Prompt("question")).collectList().block());
        } finally {server.stop(0);}
    }
}
