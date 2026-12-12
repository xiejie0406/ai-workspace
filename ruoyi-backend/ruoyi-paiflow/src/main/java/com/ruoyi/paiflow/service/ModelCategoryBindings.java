package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.ModelRecord;
import com.ruoyi.paiflow.mapper.ModelMetadataMapper;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;

/** 原类别先官方同名、再按当前平台owner去重；绑定随中心模型版本冻结。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ModelCategoryBindings {
 private final ModelMetadataMapper mapper;
 public ModelCategoryBindings(ModelMetadataMapper mapper){this.mapper=mapper;}
 void freeze(ModelRecord model,long version,Map<Long,JSONObject> official){
  var selection=JSON.parseObject(model.getConfigurationJson()).getJSONObject("modelCategoryReq");if(selection==null)return;
  for(String key:List.of("modelCategory","modelScenario")){
   String prefix=key.equals("modelCategory")?"category":"scene";var ids=new LinkedHashSet<Long>();var input=selection.getJSONArray(prefix+"SystemIds");if(input!=null)for(Object raw:input)ids.add(ModelService.positive(raw,"category"));
   var custom=selection.getJSONObject(prefix+"Custom");Long customId=null;
   if(custom!=null){String name=custom.getString("customName").trim();long pid=ModelService.positive(custom.get("pid"),"pid");var parent=official.get(pid);if(parent==null||!key.equals(parent.getString("key")))throw error("自定义类别父维度不存在",409);
    var same=official.values().stream().filter(row->row.getLongValue("pid")==pid&&name.equals(row.getString("name"))).toList();
    if(!same.isEmpty())ids.add(same.get(0).getLong("id"));else{String hash=sha(name);var row=mapper.custom(model.getSpaceId(),model.getOwnerUserId(),key,hash);if(row==null){row=new HashMap<>();row.put("space",model.getSpaceId());row.put("owner",model.getOwnerUserId());row.put("key",key);row.put("hash",hash);row.put("pid",pid);row.put("name",name);if(mapper.insertCustom(row)!=1)throw error("自定义类别保存失败",409);}else if(!name.equals(row.get("name")))throw error("自定义类别名称摘要冲突",409);customId=((Number)row.get("id")).longValue();}
   }
   for(long id:ids)mapper.bind(version,model.getId(),model.getSpaceId(),key,"SYSTEM",id);if(customId!=null)mapper.bind(version,model.getId(),model.getSpaceId(),key,"CUSTOM",customId);
  }
  for(String key:List.of("languageSupport","contextLengthTag")){Object id=selection.get(key.equals("languageSupport")?"languageSystemId":"contextLengthSystemId");if(id!=null)mapper.bind(version,model.getId(),model.getSpaceId(),key,"SYSTEM",ModelService.positive(id,key));}
 }
 List<JSONObject> project(ModelRecord model,Map<Long,JSONObject> official){
  if(model.getLatestVersionId()==null)return List.of();var bindings=mapper.bindings(model.getLatestVersionId(),model.getSpaceId());var nodes=new LinkedHashMap<String,JSONObject>();
  for(var binding:bindings){long id=((Number)binding.get("id")).longValue();String source=(String)binding.get("source");if("CUSTOM".equals(source)){var name=binding.get("name");if(!(name instanceof String)||!(binding.get("pid") instanceof Number pid))throw error("模型固定自定义类别关系缺失",409);addOfficial(pid.longValue(),official,nodes,new HashSet<>());nodes.put("CUSTOM:"+id,JSONObject.of("id",id,"key",binding.get("key"),"name",name,"sortOrder",0,"source","CUSTOM","pid",pid.longValue(),"children",new JSONArray()));}else addOfficial(id,official,nodes,new HashSet<>());}
  var roots=new ArrayList<JSONObject>();for(var node:nodes.values()){long pid=node.getLongValue("pid");if(pid==0)roots.add(node);else{var parent=nodes.get("SYSTEM:"+pid);if(parent==null)throw error("模型类别父节点缺失",409);parent.getJSONArray("children").add(node);}}
  Comparator<JSONObject> order=Comparator.comparingInt((JSONObject o)->o.getIntValue("sortOrder")).reversed().thenComparing(o->o.getLong("id"),Comparator.reverseOrder());roots.sort(order);for(var node:nodes.values()){node.getJSONArray("children").sort((a,b)->order.compare((JSONObject)a,(JSONObject)b));node.remove("pid");}return roots;
 }
 private static void addOfficial(long id,Map<Long,JSONObject> official,Map<String,JSONObject> nodes,Set<Long> path){if(nodes.containsKey("SYSTEM:"+id))return;if(!path.add(id))throw error("模型系统类别存在循环",409);var row=official.get(id);if(row==null)throw error("模型固定系统类别已缺失",409);long pid=row.getLongValue("pid");if(pid!=0)addOfficial(pid,official,nodes,path);nodes.put("SYSTEM:"+id,JSONObject.of("id",id,"key",row.get("key"),"name",row.get("name"),"sortOrder",row.getIntValue("sortOrder"),"source","SYSTEM","pid",pid,"children",new JSONArray()));}
}
