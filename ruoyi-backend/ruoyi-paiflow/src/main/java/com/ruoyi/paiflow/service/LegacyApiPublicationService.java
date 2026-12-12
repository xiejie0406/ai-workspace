package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.*;

/** 原API创建/读取入口共用唯一正式渠道登记，不复制旧Tenant账户和读取即披露的AppSecret。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyApiPublicationService {
 private final PublicationManagementService publications;private final ApplicationService apps;private final PublicationPreparationService preparations;private final com.ruoyi.paiflow.mapper.ApiKeyMapper api;
 public LegacyApiPublicationService(PublicationManagementService publications,ApplicationService apps,PublicationPreparationService preparations,com.ruoyi.paiflow.mapper.ApiKeyMapper api){this.publications=publications;this.apps=apps;this.preparations=preparations;this.api=api;}
 @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
 public JSONObject info(long bot,String header){var detail=publications.detail(bot,header);var prepared=publications.prepare(bot,header,"API");var choices=new ArrayList<JSONObject>();for(var app:apps.legacyList(header)){if(!Objects.equals(app.getLong("botId"),bot)||!"READY".equals(app.getString("state")))continue;var row=api.publication(app.getString("id"));if(row!=null&&number(row.get("workflowVersionId"))==app.getLongValue("workflowVersionId")&&number(row.get("applicationRevision"))==app.getLongValue("revision"))choices.add(app);}if(choices.size()>1)throw new ServiceException("多个实际API渠道登记，请先明确选择应用，不能静默取最新",409);var result=new JSONObject();if(!choices.isEmpty()){var app=choices.getFirst();result.putAll(JSONObject.of("botId",bot,"botName",detail.get("botName"),"appId",app.get("id"),"appName",app.get("name"),"appKey",null,"appSecret",null,"serviceUrl","/paiflow/public/applications/"+app.getString("id")+"/invoke","flowId",app.get("workflowId"),"applicationRevision",app.get("revision"),"workflowVersionId",app.get("workflowVersionId"),"state","ACTIVE","channel","API","authType","X-PaiFlow-API-Key","credentialDisclosure","create_once_via_key_management"));}var data=prepared.getJSONObject("data");result.put("apiPreparations",data==null?new JSONArray():data.get("preparations"));return result;}
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public JSONObject publish(String header,JSONObject body){if(body==null||!body.keySet().equals(Set.of("botId","appId","preparationId","applicationRevision","workflowVersionId"))||!(body.get("appId") instanceof String app)||!(body.get("preparationId") instanceof String id)||!id.matches("[0-9a-f-]{36}"))throw new ServiceException("API创建必须携先前准确选择的应用、preparationId及固定版本",409);long bot=ConversationService.positive(body.get("botId")),revision=number(body.get("applicationRevision")),version=ConversationService.positive(body.get("workflowVersionId"));var prepared=preparations.detail(id);if(!"API".equals(prepared.getString("channel"))||!app.equals(prepared.get("applicationId"))||prepared.getLongValue("agentId")!=bot||prepared.getLongValue("applicationRevision")!=revision||prepared.getLongValue("workflowVersionId")!=version)throw new ServiceException("API准备与先前选定应用/智能体/版本不一致",409);return publications.execute(bot,header,JSONObject.of("publishType","API","action","PUBLISH","publishData",JSONObject.of("preparationId",id,"enableAuth",true,"authType","X-PaiFlow-API-Key")));}
 private static long number(Object value){if(!(value instanceof Number n)||n.longValue()<0||!n.toString().matches("[0-9]{1,18}"))throw new ServiceException("API固定版本或渠道登记字段无效",409);return n.longValue();}
}
