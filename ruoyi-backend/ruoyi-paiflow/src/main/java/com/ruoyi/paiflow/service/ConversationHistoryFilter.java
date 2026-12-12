package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import java.util.Set;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/**
 * 原WorkflowBotChatServiceImpl.filterContent/shouldRemove的纯协议迁移。
 * 只处理由中心正式消息源重建的列表，不授予调用权限、不从浏览器显示历史建立模型历史。
 * 保留原算法对工作流问答项及后一项、列表首text项和removeNext的处理顺序。
 */
public final class ConversationHistoryFilter {
    private ConversationHistoryFilter(){}
    public static JSONArray filter(JSONArray messages){
        if(messages==null||messages.size()>1000)throw error("正式会话历史缺失或超过预算",413);
        RunJsonBoundary.check(JSONObject.of("messages",messages),2*1024*1024);
        var filtered=new JSONArray();boolean removeNext=false;
        for(Object raw:messages){
            if(!(raw instanceof JSONObject message))throw error("正式会话历史消息格式无效",400);
            Object content=message.get("content");
            if(content instanceof JSONArray items){
                for(Object item:items){
                    if(item instanceof JSONObject part&&"text".equals(part.get("type"))){
                        // 原DTO只拷贝role/content/content_type，且仅取列表中第一项text。
                        filtered.add(JSONObject.of("role",message.get("role"),"content",part.get("text"),"content_type",message.get("content_type")));
                        break;
                    }
                }
            }else{
                boolean remove=workflowValue(content);
                if(!removeNext&&!remove)filtered.add(JSON.parseObject(message.toJSONString(JSONWriter.Feature.WriteMapNullValue)));
                removeNext=remove;
            }
        }
        return filtered;
    }
    static boolean workflowValue(Object content){
        try{var value=JSON.parseObject(String.valueOf(content));return value!=null&&Set.of("direct","option").contains(value.getString("type"));}
        catch(RuntimeException ignored){return false;}
    }
}
