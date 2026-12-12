package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原debugToolV2的四位置及递归dft取值；Schema、出口、认证始终来自中心已固定配置。 */
final class ToolDebugProtocol {
    private ToolDebugProtocol(){}
    static JSONObject payload(ToolRuntimeCatalog.Fixed fixed,JSONObject request) {
        var api=fixed.configuration().getJSONObject("openApiSchema");var op=ToolSchema.operations(api).get(fixed.descriptor().getString("operationId"));
        String endpoint=api.getJSONArray("servers").getJSONObject(0).getString("url")+op.path();
        if(request.get("endPoint")!=null && !endpoint.equals(request.getString("endPoint")) || request.get("method")!=null && !op.method().equalsIgnoreCase(request.getString("method")))throw error("调试出口或方法与固定工具版本不一致",409);
        if(request.get("authInfo")!=null && !request.getString("authInfo").isBlank() && !"{}".equals(request.getString("authInfo")))throw error("调试不能提交浏览器认证材料",400);
        var web=request.get("webSchema") instanceof String text?JSON.parseObject(text):request.getJSONObject("webSchema");if(web==null || !(web.get("toolRequestInput") instanceof JSONArray fields))throw error("调试缺少原输入参数表",422);
        var positions=JSONObject.of("header",new JSONObject(),"query",new JSONObject(),"path",new JSONObject(),"body",new JSONObject());
        for(Object raw:fields){if(!(raw instanceof JSONObject field))throw error("调试参数形状无效",422);String location=field.getString("location"),name=ToolSchema.text(field.get("name"),128,"参数名");if(location==null || !positions.containsKey(location))throw error("调试参数位置无效",422);if(positions.getJSONObject(location).containsKey(name))throw error("调试参数重复",422);positions.getJSONObject(location).put(name,value(field,0));}
        var known=new HashSet<String>();var parameters=op.schema().getJSONArray("parameters");if(parameters!=null)for(Object raw:parameters){var field=(JSONObject)raw;String location=field.getString("in"),name=field.getString("name");known.add(location+":"+name);var values=positions.getJSONObject(location);Object selected=values.get(name);if(!values.containsKey(name)&&field.getJSONObject("schema").containsKey("default")){selected=field.getJSONObject("schema").get("default");values.put(name,selected);}if(Boolean.TRUE.equals(field.get("required"))||selected!=null)ToolJsonSchema.validate(selected,field.getJSONObject("schema"),api,location+"/"+name);}
        for(String location:List.of("header","query","path"))for(String name:positions.getJSONObject(location).keySet())if(!known.contains(location+":"+name))throw error("调试包含固定版本未声明的参数",422);
        var body=op.schema().getJSONObject("requestBody");if(body==null && !positions.getJSONObject("body").isEmpty())throw error("固定工具没有请求体",422);
        if(body!=null){var schema=body.getJSONObject("content").getJSONObject("application/json").getJSONObject("schema");ToolJsonSchema.validate(positions.getJSONObject("body"),schema,api,"body");}
        var message=new JSONObject();for(var position:positions.entrySet())if(position.getValue() instanceof JSONObject values && !values.isEmpty())message.put(position.getKey(),Base64.getEncoder().encodeToString(ToolSchema.pythonJson(values).getBytes(StandardCharsets.UTF_8)));
        return JSONObject.of("header",JSONObject.of("app_id",fixed.descriptor().get("legacyAppId")),"parameter",JSONObject.of("tool_id",fixed.descriptor().get("pluginId"),"operation_id",fixed.descriptor().get("operationId"),"version",fixed.descriptor().get("legacyVersion")),"payload",JSONObject.of("message",message));
    }
    private static Object value(JSONObject field,int depth) {
        if(depth>32)throw error("调试参数嵌套超限",413);String type=field.getString("type");Object raw=field.containsKey("dft")?field.get("dft"):field.get("default");
        try{return switch(type==null?"":type){case "object"->{var out=new JSONObject();var children=field.getJSONArray("children");if(children!=null)for(Object child:children){var item=(JSONObject)child;String name=ToolSchema.text(item.get("name"),128,"参数名");if(out.containsKey(name))throw error("嵌套调试参数重复",422);out.put(name,value(item,depth+1));}yield out;}
            case "array"->{var out=new JSONArray();var children=field.getJSONArray("children");if(children!=null)for(Object child:children)out.add(value((JSONObject)child,depth+1));yield out;}
            case "number"->Double.valueOf(String.valueOf(raw));case "integer"->Long.valueOf(String.valueOf(raw));case "boolean"->Boolean.valueOf(String.valueOf(raw));case "string"->raw;default->throw error("调试参数类型无效",422);};}
        catch(com.ruoyi.common.exception.ServiceException ex){throw ex;}catch(RuntimeException ex){throw error("调试参数值与声明类型不一致",422);}
    }
}
