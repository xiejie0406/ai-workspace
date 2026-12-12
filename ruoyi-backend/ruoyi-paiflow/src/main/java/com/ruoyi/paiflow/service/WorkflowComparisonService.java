package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.*;
import com.ruoyi.paiflow.domain.WorkflowRecord;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原提示比较正文归属于当前空间与用户；删除比较构建保留历史，仅禁止再次启动。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowComparisonService {
    private final WorkflowComparisonMapper mapper;private final WorkflowMapper records;private final WorkflowService workflows;
    private final DefaultPersonalSpaceService defaults;private final ResourceAccessService access;
    public WorkflowComparisonService(WorkflowComparisonMapper mapper,WorkflowMapper records,WorkflowService workflows,DefaultPersonalSpaceService defaults,ResourceAccessService access){this.mapper=mapper;this.records=records;this.workflows=workflows;this.defaults=defaults;this.access=access;}
    private long space(String header,String permission){var selected=defaults.select(header,null,permission);Long space=defaults.existing(selected,permission);if(space==null)throw error("当前空间没有可访问的提示比较",404);return space;}
    private Map<String,Object> prompt(long space,Object key){access.requireSpace(space,"paiflow:prompt:query",3,false);var row=mapper.prompt(text(key,64),space);if(row==null)throw error("提示词不存在或不属于当前空间",404);return row;}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public String save(String header,JSONArray body){
        if(body==null||body.isEmpty()||body.size()>32)throw error("提示比较须包含1至32组",400);RunJsonBoundary.check(body,2*1024*1024);
        long actor=access.requirePermission("paiflow:prompt:edit"),space=space(header,"paiflow:prompt:edit");
        if(!(body.get(0) instanceof JSONObject first))throw error("提示比较组格式无效",400);String flowId=text(first.get("flowId"),64);
        var workflow=workflows.requireFlow(flowId,space,"paiflow:workflow:query",3,true);var rows=new ArrayList<Map<String,Object>>();var unique=new HashSet<String>();
        for(Object raw:body){if(!(raw instanceof JSONObject value))throw error("提示比较组格式无效",400);RunJsonBoundary.fields(value,Set.of("flowId","promptId","type","data"),Set.of());
            if(!flowId.equals(value.get("flowId"))||!(value.get("data") instanceof JSONObject))throw error("比较组必须属于同一工作流并包含原配置对象",400);
            Object type=value.get("type");if(!(type instanceof Integer)||((Integer)type)<0||((Integer)type)>100)throw error("比较组类型无效",400);
            var prompt=prompt(space,value.get("promptId"));String key=prompt.get("id")+":"+type;if(!unique.add(key))throw error("提示比较组重复",400);
            var row=new LinkedHashMap<String,Object>();row.put("workflowId",workflow.getId());row.put("flowId",flowId);row.put("spaceId",space);row.put("ownerUserId",actor);row.put("promptId",prompt.get("id"));row.put("promptKey",prompt.get("promptKey"));row.put("type",type);row.put("data",((JSONObject)value.get("data")).toJSONString(JSONWriter.Feature.WriteMapNullValue));rows.add(row);
        }
        current(actor,space,"paiflow:prompt:edit");mapper.clear(workflow.getId(),actor,space);for(var row:rows)if(mapper.insert(row)!=1)throw error("提示比较保存失败",500);
        return LocalDateTime.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
    public List<JSONObject> list(String header,String key){long actor=access.requirePermission("paiflow:prompt:query"),space=space(header,"paiflow:prompt:query");var prompt=prompt(space,key);var rows=mapper.list(((Number)prompt.get("id")).longValue(),actor,space);if(rows.size()>1000)throw error("提示比较超过读取预算",413);var result=new ArrayList<JSONObject>();for(var row:rows){workflows.require(((Number)row.get("workflowId")).longValue(),space,"paiflow:workflow:query",3,false);var view=new JSONObject(row);view.remove("workflowId");result.add(view);}current(actor,space,"paiflow:prompt:query");return result;}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void remove(String header,JSONObject body){if(body==null)throw error("比较删除请求不能为空",400);RunJsonBoundary.fields(body,Set.of("flowId","version"),Set.of());long actor=access.requirePermission("paiflow:workflow:edit"),space=space(header,"paiflow:workflow:edit");var workflow=workflows.requireFlow(text(body.get("flowId"),64),space,"paiflow:workflow:edit",3,true);String comparison=text(body.get("version"),36);if(!comparison.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw error("比较构建标识无效",400);if(mapper.debugCount(workflow.getId(),actor,comparison)==0)throw error("比较构建不存在或不属于当前用户",404);current(actor,space,"paiflow:workflow:edit");mapper.retire(workflow.getId(),actor,comparison);}
    public void requireActiveDebug(long version){var fixed=records.version(version);if(fixed!=null&&"comparison".equals(fixed.getDebugMode())&&mapper.retired(fixed.getWorkflowId(),fixed.getDebugOwnerUserId(),fixed.getDebugComparisonId())>0)throw error("此比较构建已删除，请重新构建",410);}
    private void current(long actor,long space,String permission){if(access.requirePermission(permission)!=actor)throw error("比较操作主体已变化",403);access.requireSpace(space,permission,3,false);}
    private static String text(Object raw,int max){String value=raw instanceof Number?raw.toString():raw instanceof String?(String)raw:null;if(value==null||value.isBlank()||value.length()>max)throw error("提示比较标识为空或超限",400);return value;}
}
