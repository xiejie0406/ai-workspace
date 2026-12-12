package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 对应原VariablePool.do_validate的Draft7成功条件；只拒绝不可能的成功，不转换或补默认值。 */
final class OriginalNodeOutputSchema {
 private OriginalNodeOutputSchema(){}
 static void validate(JSONObject node,JSONObject outputs){var properties=new JSONObject();var required=new JSONArray();var fields=node.getJSONObject("data").getJSONArray("outputs");if(fields==null)throw error("原节点输出声明缺失",409);for(Object raw:fields){var field=(JSONObject)raw;String name=field.getString("name");if(name==null||properties.containsKey(name)||!(field.get("schema") instanceof JSONObject schema))throw error("原节点输出声明无效",409);properties.put(name,schema);if(field.getBooleanValue("required",false))required.add(name);}var schema=JSONObject.of("type","object","properties",properties);if(!required.isEmpty())schema.put("required",required);try{ToolJsonSchema.validate(outputs,schema,null,"原变量池输出");}catch(com.ruoyi.common.exception.ServiceException invalid){throw error("原变量池输出不符，不能据此接受节点成功",403);}}
}
