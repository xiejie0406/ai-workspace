package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.AgentPromptTemplateMapper;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 原PromptTemplate分页/搜索/三字段拆分/逐次占位参数提取，当前正文由中心提示表提供。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","prompt-library.enabled"},havingValue="true")
public class AgentPromptTemplateService {
    private final AgentPromptTemplateMapper mapper;private final ResourceAccessService access;
    public AgentPromptTemplateService(AgentPromptTemplateMapper mapper,ResourceAccessService access){this.mapper=mapper;this.access=access;}
    public JSONObject list(int current,int pageSize,String search){
        long actor=access.requirePermission("paiflow:workflow:query");if(current<1||pageSize<1||pageSize>1000)throw error("模板分页参数无效",400);
        if(search!=null&&search.length()>30)throw error("模板搜索条件不能超过30字符",400);String decoded=null;boolean invalid=false;
        if(search!=null)try{decoded=URLDecoder.decode(search,StandardCharsets.UTF_8);}catch(IllegalArgumentException malformed){invalid=true;}
        var rows=mapper.templates();if(rows.size()>1000)throw error("官方Agent模板超过读取预算",413);var matches=new ArrayList<JSONObject>();
        if(!invalid)for(var row:rows){if(row.kind!=3||row.official!=1||row.spaceId!=null||row.deleted!=0)throw error("Agent模板官方范围不一致",409);var payload=ModelMessageSources.sourceObject(row.payloadJson);if(payload==null||!"original-agent-prompt".equals(payload.get("sourceKind")))throw error("Agent模板来源标记缺失",409);String prompt=payload.getString("prompt"),description=payload.getString("description");
            // 原URLDecoder后LIKE通配符全部转义，此处名称/描述/原prompt字符串包含等价且不引入SQL通配符。
            if(decoded!=null&&!contains(row.name,decoded)&&!contains(description,decoded)&&!contains(prompt,decoded))continue;
            ConfigInfoService.requirePublicValue(payload.getString("adaptationModel"));var body=object(prompt,"原提示正文");var sourceModel=object(payload.getString("adaptationModel"),"原适配模型说明");var view=JSONObject.of("id",row.id,"sourceTemplateId",payload.get("sourceTemplateId"),"uid","-1","name",row.name,"description",description,"deleted",false,"prompt",prompt,"createdTime",date(row.createTime),"updatedTime",date(row.updateTime),"nodeCategory",payload.get("nodeCategory"),"adaptationModel",payload.get("adaptationModel"),"jsonAdaptationModel",sourceModel,"maxLoopCount",payload.get("maxLoopCount"),"inputs",extractInputs(prompt),"adaptationModelStatus","requires_current_selection");
            for(String key:List.of("characterSettings","thinkStep","userQuery")){if(!(body.get(key) instanceof String))throw error("原提示三字段结构不完整",409);view.put(key,body.get(key));}matches.add(view);
        }
        RunJsonBoundary.check(matches,4*1024*1024);if(access.requirePermission("paiflow:workflow:query")!=actor)throw error("模板读取主体已变化",403);long from=(long)(current-1)*pageSize;return JSONObject.of("pageData",from>=matches.size()?List.of():matches.subList((int)from,(int)Math.min(from+pageSize,matches.size())),"totalCount",matches.size());
    }
    static List<JSONObject> extractInputs(String prompt){var result=new ArrayList<JSONObject>();var matcher=Pattern.compile("\\{\\{(.*?)\\}\\}").matcher(prompt);while(matcher.find())result.add(JSONObject.of("name",matcher.group(1).trim()));return result;}
    private static String date(java.util.Date value){return value==null?null:com.ruoyi.common.utils.DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss",value);}
    private static boolean contains(String value,String search){return value!=null&&value.toLowerCase(java.util.Locale.ROOT).contains(search.toLowerCase(java.util.Locale.ROOT));}
    private static JSONObject object(String json,String label){try{var value=JSON.parseObject(json);if(value==null)throw new IllegalArgumentException();return value;}catch(RuntimeException bad){throw error(label+"不是有效对象",409);}}
    private static ServiceException error(String message,int code){return new ServiceException(message,code);}
}
