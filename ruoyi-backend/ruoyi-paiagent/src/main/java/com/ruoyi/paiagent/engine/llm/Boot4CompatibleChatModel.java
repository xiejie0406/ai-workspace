package com.ruoyi.paiagent.engine.llm;

import com.alibaba.fastjson2.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.net.Proxy;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import okhttp3.*;
import org.springframework.ai.chat.model.*;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.chat.prompt.*;
import org.springframework.ai.chat.metadata.*;
import org.springframework.ai.model.function.FunctionCallback;
import reactor.core.publisher.Flux;

/** 保留原Spring AI消息契约，以固定HTTP协议避开M5 OpenAiApi与Spring7的二进制冲突。 */
public final class Boot4CompatibleChatModel implements ChatModel {
    private final String endpoint, apiKey, model;
    private final Double temperature;
    private final Map<String,FunctionCallback> functions = new LinkedHashMap<>();
    private final OkHttpClient client = new OkHttpClient.Builder().proxy(Proxy.NO_PROXY)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).callTimeout(180, TimeUnit.SECONDS).build();
    public Boot4CompatibleChatModel(String endpoint, String apiKey, String model, Double temperature,
                                    List<FunctionCallback> callbacks) {
        this.endpoint=endpoint;this.apiKey=apiKey;this.model=model;this.temperature=temperature;
        if (callbacks != null) for (FunctionCallback callback:callbacks) functions.put(callback.getName(),callback);
    }
    @Override public ChatResponse call(Prompt prompt) {
        final ChatResponse[] result = new ChatResponse[1];
        execute(prompt,false,response -> result[0]=response,() -> false);
        return result[0];
    }
    @Override public Flux<ChatResponse> stream(Prompt prompt) {
        return Flux.create(sink -> {
            try { execute(prompt,true,sink::next,sink::isCancelled); if(!sink.isCancelled()) sink.complete(); }
            catch (Throwable failure) { sink.error(failure); }
        });
    }
    private void execute(Prompt prompt, boolean stream, Consumer<ChatResponse> emit,
                         java.util.function.BooleanSupplier cancelled) {
        List<JSONObject> messages = messages(prompt);
        for (int step=0;step<5;step++) {
            if(cancelled.getAsBoolean()) return;
            JSONObject request=new JSONObject();request.put("model",model);request.put("temperature",temperature);
            request.put("messages",messages);request.put("stream",stream);
            ChatOptions options=prompt.getOptions();
            if(options!=null) {
                put(request,"model",options.getModel());put(request,"temperature",options.getTemperature());
                put(request,"max_tokens",options.getMaxTokens());put(request,"top_p",options.getTopP());
                put(request,"frequency_penalty",options.getFrequencyPenalty());put(request,"presence_penalty",options.getPresencePenalty());
                put(request,"stop",options.getStopSequences());
            }
            if(!functions.isEmpty()) {
                List<Object> tools=new ArrayList<>();
                for(var function:functions.values()) tools.add(Map.of("type","function","function",Map.of(
                    "name",function.getName(),"description",Objects.toString(function.getDescription(),""),
                    "parameters",JSON.parseObject(function.getInputTypeSchema()))));
                request.put("tools",tools);
            }
            Request http=new Request.Builder().url(endpoint).header("Authorization","Bearer "+apiKey)
                .header("Accept",stream?"text/event-stream":"application/json")
                .post(RequestBody.create(JSON.toJSONString(request),MediaType.get("application/json; charset=utf-8"))).build();
            JSONObject assistant=new JSONObject();assistant.put("role","assistant");
            try(Response response=client.newCall(http).execute()) {
                if(!response.isSuccessful() || response.body()==null)
                    throw new IllegalStateException("模型请求失败，HTTP "+response.code());
                if(stream && response.header("Content-Type","").contains("text/event-stream")) {
                    assistant=readStream(response,emit,cancelled);
                } else {
                    byte[] bytes=response.body().byteStream().readNBytes(16*1024*1024+1);
                    if(bytes.length>16*1024*1024) throw new IOException("模型响应超过上限");
                    JSONObject payload=JSON.parseObject(new String(bytes,StandardCharsets.UTF_8));
                    if(payload.containsKey("error")) throw new IllegalStateException("模型返回错误响应");
                    JSONObject choice=firstChoice(payload);assistant=choice.getJSONObject("message");
                    if(assistant==null) throw new IOException("模型响应缺少message");
                    if(!hasCalls(assistant)) emit.accept(response(payload,choice,Objects.toString(assistant.get("content"),"")));
                }
            } catch(IOException failure) { throw new IllegalStateException("模型请求或响应读取失败",failure); }
            if(cancelled.getAsBoolean()) return;
            if(!hasCalls(assistant)) return;
            messages.add(assistant);
            for(Object item:assistant.getJSONArray("tool_calls")) {
                if(cancelled.getAsBoolean()) return;
                JSONObject call=(JSONObject)item;JSONObject function=call.getJSONObject("function");
                String name=function.getString("name");FunctionCallback registered=functions.get(name);
                if(registered==null) throw new IllegalArgumentException("模型请求了未注册工具: "+name);
                String output=registered.call(Objects.toString(function.get("arguments"),"{}"));
                if(output!=null && output.length()>1024*1024) throw new IllegalStateException("工具输出超过上限");
                JSONObject tool=new JSONObject();tool.put("role","tool");tool.put("tool_call_id",call.getString("id"));
                tool.put("name",name);tool.put("content",output);messages.add(tool);
            }
        }
        throw new IllegalStateException("达到最大函数调用次数限制");
    }
    private JSONObject readStream(Response response,Consumer<ChatResponse> emit,
                                   java.util.function.BooleanSupplier cancelled) throws IOException {
        JSONObject assistant=new JSONObject();assistant.put("role","assistant");
        StringBuilder text=new StringBuilder(), data=new StringBuilder();
        Map<Integer,JSONObject> calls=new TreeMap<>();
        boolean[] terminal={false};
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(response.body().byteStream(),StandardCharsets.UTF_8))) {
            String line;int total=0;
            while(!cancelled.getAsBoolean() && (line=reader.readLine())!=null) {
                total+=line.length();if(total>16*1024*1024) throw new IOException("模型流响应超过上限");
                if(line.startsWith("data:")) { if(data.length()>0)data.append('\n');data.append(line.substring(5).stripLeading()); }
                else if(line.isEmpty() && data.length()>0) {
                    if(consumeFrame(data.toString(),calls,text,emit,terminal)) break;
                    data.setLength(0);
                }
            }
            if(data.length()>0) consumeFrame(data.toString(),calls,text,emit,terminal);
        }
        if(!cancelled.getAsBoolean() && !terminal[0]) throw new IOException("模型流在完成事件前中断");
        assistant.put("content",text.toString());
        if(!calls.isEmpty()) assistant.put("tool_calls",new JSONArray(calls.values()));
        return assistant;
    }
    private boolean consumeFrame(String data,Map<Integer,JSONObject> calls,StringBuilder text,Consumer<ChatResponse> emit,boolean[] terminal) throws IOException {
        if(data.equals("[DONE]")) {terminal[0]=true;return true;}
        JSONObject payload=JSON.parseObject(data);
        if(payload.containsKey("error")) throw new IOException("模型流返回错误响应");
        JSONArray choices=payload.getJSONArray("choices");
        if(choices==null || choices.isEmpty()) { if(payload.containsKey("usage")) emit.accept(response(payload,new JSONObject(),""));return false; }
        JSONObject choice=choices.getJSONObject(0),delta=choice.getJSONObject("delta");
        if(choice.getString("finish_reason")!=null)terminal[0]=true;
        if(delta==null) delta=choice.getJSONObject("message");
        String content=delta==null?null:delta.getString("content");
        if(content!=null) { text.append(content);emit.accept(response(payload,choice,content)); }
        JSONArray parts=delta==null?null:delta.getJSONArray("tool_calls");
        if(parts!=null) for(Object value:parts) {
            JSONObject part=(JSONObject)value;int index=part.getIntValue("index");
            JSONObject call=calls.computeIfAbsent(index,key -> {JSONObject c=new JSONObject();c.put("type","function");c.put("function",new JSONObject());return c;});
            if(part.getString("id")!=null)call.put("id",part.getString("id"));
            JSONObject f=part.getJSONObject("function"),target=call.getJSONObject("function");
            if(f!=null) for(String field:List.of("name","arguments")) if(f.getString(field)!=null)
                target.put(field,Objects.toString(target.get(field),"")+f.getString(field));
        }
        if(content==null && choice.getString("finish_reason")!=null && calls.isEmpty()) emit.accept(response(payload,choice,""));
        return false;
    }
    private JSONObject firstChoice(JSONObject root) throws IOException {
        JSONArray choices=root.getJSONArray("choices");
        if(choices==null||choices.isEmpty())throw new IOException("模型响应缺少choices");return choices.getJSONObject(0);
    }
    private boolean hasCalls(JSONObject assistant) { return assistant.getJSONArray("tool_calls")!=null && !assistant.getJSONArray("tool_calls").isEmpty(); }
    private ChatResponse response(JSONObject payload,JSONObject choice,String text) {
        JSONObject usage=payload.getJSONObject("usage");
        var meta=ChatResponseMetadata.builder().id(Objects.toString(payload.get("id"),""))
            .model(Objects.toString(payload.get("model"),model));
        if(usage!=null)meta.usage(new DefaultUsage(usage.getLong("prompt_tokens"),usage.getLong("completion_tokens"),usage.getLong("total_tokens")));
        var generation=new Generation(new AssistantMessage(text),ChatGenerationMetadata.builder()
            .finishReason(Objects.toString(choice.get("finish_reason"),"")).build());
        return new ChatResponse(List.of(generation),meta.build());
    }
    private List<JSONObject> messages(Prompt prompt) {
        List<JSONObject> result=new ArrayList<>();
        for(Message message:prompt.getInstructions()) {
            if(message instanceof ToolResponseMessage tools) {
                for(var tool:tools.getResponses())result.add(new JSONObject(Map.of("role","tool","tool_call_id",tool.id(),"name",tool.name(),"content",tool.responseData())));
                continue;
            }
            JSONObject mapped=new JSONObject();mapped.put("role",message.getMessageType().getValue());mapped.put("content",message.getContent());
            if(message instanceof AssistantMessage assistant && assistant.hasToolCalls()) {
                List<Object> calls=new ArrayList<>();for(var call:assistant.getToolCalls())calls.add(Map.of("id",call.id(),"type",call.type(),"function",Map.of("name",call.name(),"arguments",call.arguments())));
                mapped.put("tool_calls",calls);
            }
            if(message instanceof UserMessage user && !user.getMedia().isEmpty()) {
                List<Object> content=new ArrayList<>();content.add(Map.of("type","text","text",Objects.toString(user.getContent(),"")));
                for(var media:user.getMedia()) {
                    Object raw=media.getData();String url=raw instanceof String||raw instanceof java.net.URL?raw.toString():"data:"+media.getMimeType()+";base64,"+Base64.getEncoder().encodeToString(media.getDataAsByteArray());
                    content.add(Map.of("type","image_url","image_url",Map.of("url",url)));
                }
                mapped.put("content",content);
            }
            result.add(mapped);
        }
        return result;
    }
    private void put(JSONObject request,String key,Object value) { if(value!=null)request.put(key,value); }
}
