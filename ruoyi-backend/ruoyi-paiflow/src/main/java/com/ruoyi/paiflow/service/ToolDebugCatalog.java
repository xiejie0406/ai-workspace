package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ToolMapper;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 已保存草稿的独立调试快照，不注册为可供工作流引用的正式工具版本。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class ToolDebugCatalog {
    private final ToolMapper tools;private final ToolRuntimeCatalog catalog;private final ResourceAccessService access;
    public ToolDebugCatalog(ToolMapper tools,ToolRuntimeCatalog catalog,ResourceAccessService access){this.tools=tools;this.catalog=catalog;this.access=access;}
    public ToolRuntimeCatalog.Fixed current(long tool,long space,long actor,long revision,String version,String operation,String debugId,boolean lock) {
        access.requireSpace(space,"paiflow:tool:query",3,lock);catalog.requireOwner(space,actor,false);
        var row=lock?tools.lock(tool):tools.find(tool);
        if(row==null || ToolService.number(row,"spaceId")!=space || ToolService.number(row,"enabled")!=1)throw error("调试工具不存在或已停用",404);
        if(ToolService.number(row,"revision")!=revision)throw error("工具或草稿版本已变化，请重新读取后调试",409);
        String raw=(String)row.get("configurationJson");boolean draft=row.get("draftConfigurationJson") instanceof String;
        if(draft){var saved=JSON.parseObject((String)row.get("draftConfigurationJson"));raw=saved.getJSONObject("configuration").toJSONString(JSONWriter.Feature.WriteMapNullValue);}
        if(!draft && ToolService.number(row,"temporary")==0) {
            if(version==null || version.isBlank())throw error("调试须携带已读取的固定工具版本",409);
            var fixed=catalog.bindCurrent(space,row.get("pluginId").toString(),version,operation,JSON.parseObject(raw).getString("legacyAppId"));
            if(!ToolSchema.same(fixed.configuration(),JSON.parseObject(raw)))throw error("所选固定版本不是当前已读取配置",409);
            readonly(fixed,actor);return fixed;
        }
        var config=JSON.parseObject(raw);var api=config.getJSONObject("openApiSchema");if(!ToolSchema.operations(api).containsKey(operation))throw error("调试操作不属于已保存工具",409);
        String hash=DataRuntimeCatalog.sha(raw);var descriptor=JSONObject.of("kind","tool","provider","spark-link","version",debugId,"pluginId",row.get("pluginId"),"operationId",operation,"legacyVersion","DEBUG@"+revision,"legacyAppId",config.get("legacyAppId"),"effectClass",config.get("effectClass"),"openApiSchema",ToolOpenApi.publicOperation(api,operation),"enabled",true);
        var fixed=new ToolRuntimeCatalog.Fixed("tool-debug:"+debugId,descriptor,config,tool,0,space,ToolService.number(row,"ownerUserId"),hash);readonly(fixed,actor);return fixed;
    }
    private void readonly(ToolRuntimeCatalog.Fixed fixed,long actor) {
        if(!"read".equals(fixed.descriptor().get("effectClass")))throw error("工具调试入口仅支持准确批准的只读操作",403);
        catalog.profile(fixed,actor);
    }
}
