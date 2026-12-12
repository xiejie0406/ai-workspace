package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 旧订单/套餐界面只读投影；保留真实外部商业依赖，不迁原OrderInfoUtil的假企业年费与无条件true。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyCommercialMetadataService {
 private final SpaceService spaces;public LegacyCommercialMetadataService(SpaceService spaces){this.spaces=spaces;}
 public List<JSONObject> orders(String header,int page,int size){if(page<1||size<1||size>100||(long)(page-1)*size>Integer.MAX_VALUE)throw error("订单分页无效",400);var rows=spaces.commercial(header,null).orders();if(rows==null)throw error("商业来源没有提供订单记录",503);var copy=checked(rows);int start=(page-1)*size;return start>=copy.size()?List.of():copy.subList(start,Math.min(copy.size(),start+size));}
 public List<JSONObject> metadata(String header,boolean team){var rows=spaces.commercial(header,team).entitlements();if(rows==null)throw error("商业来源没有提供已核验套餐",503);var result=checked(rows);for(var row:result){if(!row.keySet().equals(Set.of("menu","startTime","endTime","isExpired"))||!Set.of("FREE_EDITION","PERSONAL_EDITION","TEAM_EDITION","ENTERPRISE_EDITION").contains(row.getString("menu",""))||!(row.get("startTime") instanceof String start)||start.isBlank()||!(row.get("endTime") instanceof String end)||end.isBlank()||!(row.get("isExpired") instanceof Boolean))throw error("商业套餐原字段来源不完整",503);if(team!=Set.of("TEAM_EDITION","ENTERPRISE_EDITION").contains(row.get("menu")))throw error("商业套餐类型不属于当前空间",409);}return result;}
 public boolean special(String header){Boolean value=spaces.commercial(header,null).specialUser();if(value==null)throw error("商业来源没有提供特殊用户资格",503);return value;}
 private static List<JSONObject> checked(List<JSONObject> rows){if(rows.size()>1000||rows.stream().anyMatch(Objects::isNull))throw error("商业回执记录超过预算或无效",413);var array=new JSONArray(rows);RunJsonBoundary.check(array,RunProtocolLimits.INPUT_BYTES);return JSON.parseArray(array.toJSONString(),JSONObject.class);}
}
