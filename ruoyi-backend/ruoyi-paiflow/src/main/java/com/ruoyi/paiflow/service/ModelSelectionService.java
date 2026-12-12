package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ModelRecord;
import com.ruoyi.paiflow.mapper.ModelMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 原 LLMService 的目录投影、稳定 llmId 和精度算法；目录不向浏览器发送供应商凭据。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ModelSelectionService {
    private final ModelMapper mapper;
    private final ModelService models;
    private final DefaultPersonalSpaceService spaces;
    private final ResourceAccessService access;
    private ModelCommonMetadataService official;
    @org.springframework.beans.factory.annotation.Autowired public void useOfficialMetadata(ModelCommonMetadataService metadata){this.official=metadata;}
    public ModelSelectionService(ModelMapper mapper,ModelService models,DefaultPersonalSpaceService spaces,ResourceAccessService access) {
        this.mapper=mapper;this.models=models;this.spaces=spaces;this.access=access;
    }
    private Long scope(String header) {return spaces.existing(spaces.select(header,null,"paiflow:model:query"),"paiflow:model:query");}
    public List<JSONObject> botModels(String header) {
        Long space=scope(header);if(space==null)return List.of();
        var result=new ArrayList<JSONObject>();
        for(var row:available(space)) {
            var config=JSON.parseObject(row.getConfigurationJson());
            result.add(JSONObject.of("modelId",row.getId(),"modelName",row.getName(),"modelDomain",config.get("domain"),"modelIcon",config.get("icon"),"isCustom",true));
        }
        access.requireSpace(space,"paiflow:model:query",3,false);return result;
    }
    public JSONObject authList(String header,String scene,String nodeType) {
        if(!"workflow".equals(scene))throw new ServiceException("当前模型目录只支持工作流场景",400);
        if(nodeType!=null && (nodeType.length()>100 || !nodeType.matches("[A-Za-z0-9_-]*")))throw new ServiceException("节点类型无效",400);
        Long space=scope(header);var values=new JSONArray();
        if(space!=null) {
            for(var row:available(space))values.add(selection(row));
            access.requireSpace(space,"paiflow:model:query",3,false);
        }
        var market=new JSONArray();if(space!=null&&official!=null)for(var value:official.list(space,null)){if(!value.getBooleanValue("enabled")||!"VALIDATED".equals(value.getString("state")))continue;var selected=JSONObject.of("id",value.get("modelId"),"llmId",stableId(value.getLongValue("modelId")),"serviceId",value.get("domain"),"name",value.get("name"),"icon",value.get("icon"),"tag",value.get("tag"),"llmSource",0,"domain",value.get("domain"),"config",precision(JSON.parseArray(value.getString("config"))).toJSONString(),"revision",value.get("revision"),"versionId",value.get("latestVersionId"),"sourceKind","MODEL_COMMON","sourceCatalogId",value.get("sourceCatalogId"),"legacySourceId",value.get("legacySourceId"),"credentialManagement","center");market.add(selected);}
        // 目录映射只提供选择；运行仍通过同一ModelRuntimeCatalog核当前用途与准确版本。
        return JSONObject.of("workflow",List.of(
            JSONObject.of("categoryName","Model Marketplace","modelList",market,"availability",official==null?"not_configured":"center_mapped"),
            JSONObject.of("categoryName","Custom Models","modelList",values,"availability","center_managed"),
            JSONObject.of("categoryName","My Models","modelList",List.of(),"availability","not_configured")));
    }
    public JSONArray configuration(String header,long id,int source) {
        if(source!=0&&source!=1)throw new ServiceException("原微调目录没有真实实现",400);
        Long space=scope(header);if(space==null)throw new ServiceException("模型不存在或不可访问",404);
        var value=source==1&&official!=null?official.detail(id,space):models.detail(id,space);if(source==1&&official==null)throw new ServiceException("官方模型明确映射未装配",503);
        return precision(JSON.parseArray(value.getString("config")));
    }
    private List<ModelRecord> available(long space) {return mapper.selectable(space);}
    static JSONObject selection(ModelRecord row) {
        var config=JSON.parseObject(row.getConfigurationJson());
        return JSONObject.of("id",row.getId(),"llmId",stableId(row.getId()),"serviceId",config.get("domain"),
            "name",row.getName(),"icon",config.get("icon"),"tag",config.get("tag"),"llmSource",0,
            "domain",config.get("domain"),"config",precision(config.getJSONArray("config")).toJSONString(),
            "revision",row.getRevision(),"versionId",row.getLatestVersionId(),"credentialManagement","center");
    }
    static long stableId(long id) {return 100000000L+(Math.abs(new Random(id).nextLong())%900000000L);}
    static JSONArray precision(JSONArray source) {
        if(source==null)return new JSONArray();var result=JSON.parseArray(source.toJSONString());
        for(Object item:result)if(item instanceof JSONObject parameter && parameter.get("precision")!=null) {
            Float value=parameter.getFloat("precision");int integer=Math.round(value);
            if(value>=1 && Math.abs(value-integer)<1e-6)parameter.put("precision",1f/(float)Math.pow(10,integer));
        }
        return result;
    }
}
