package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ConversationStatisticsMapper;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原发布统计来自正式消息与受控模型用量；调试Run不进入会话指标，缺用量不冒充零消耗。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ConversationStatisticsService {
 private static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
 private final ConversationStatisticsMapper mapper;private final AgentService agents;private final ResourceAccessService access;
 public ConversationStatisticsService(ConversationStatisticsMapper mapper,AgentService agents,ResourceAccessService access){this.mapper=mapper;this.agents=agents;this.access=access;}
 @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
 public JSONObject read(long bot,String header,Integer days){
  if(days!=null&&(days<1||days>365))throw error("统计天数须为1至365",400);var source=agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);long space=agent.getLongValue("spaceId"),actor=access.requirePermission("paiflow:publication:query");access.requireSpace(space,"paiflow:publication:query",3,false);
  LocalDateTime since=days==null?null:LocalDate.now(ZONE).minusDays(days).atStartOfDay(ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();var facts=new ArrayList<Map<String,Object>>(mapper.facts(bot,space,since));facts.addAll(mapper.agentFacts(bot,space,since));if(facts.size()>100000)throw error("统计明细超过单次读取预算",413);facts=normalizeAgentUsage(facts);if(since!=null)for(var row:facts)if(row.get("billingTime") instanceof LocalDateTime billing&&billing.isBefore(since))row.put("usageExcluded",true);
  JSONObject output=aggregate(facts,days!=null);
  var after=agents.legacyDetail(bot,header);if(!Objects.equals(source.getLong("revision"),after.getLong("revision")))throw error("统计期间智能体已变化",409);if(access.requirePermission("paiflow:publication:query")!=actor)throw error("统计主体已变化",403);access.requireSpace(space,"paiflow:publication:query",3,false);return output;
 }
 private static final class Totals {
  final Set<Object> messages=new HashSet<>(),chats=new HashSet<>(),users=new HashSet<>(),operations=new HashSet<>();long tokens;boolean complete=true;
  void add(Map<String,Object> row){add(row,true);}
  void add(Map<String,Object> row,boolean includeUsage){messages.add(row.get("messageId"));chats.add(row.get("chatId"));users.add(row.get("ownerUserId"));if(!Set.of("COMPLETED","FAILED","CANCELLED").contains(row.get("runState"))||row.get("pendingChildren") instanceof Number pending&&pending.longValue()>0)complete=false;
   if(!includeUsage||Boolean.TRUE.equals(row.get("usageExcluded")))return;
   Object id=row.get("operationId");if(id==null||!operations.add(id))return;
   String raw=(String)row.get("usageJson");if(raw==null){complete=false;return;}JSONObject usage;try{usage=JSON.parseObject(raw);}catch(RuntimeException invalid){throw error("模型正式用量记录损坏",409);}Object total=usage==null?null:usage.get("total_tokens");if(!(total instanceof Number number)||number instanceof Float||number instanceof Double||number instanceof java.math.BigDecimal||number instanceof java.math.BigInteger integer&&integer.bitLength()>63||number.longValue()<0)throw error("模型正式用量记录不是有效整数",409);
   try{tokens=Math.addExact(tokens,number.longValue());}catch(ArithmeticException overflow){throw error("模型用量累计超限",413);}if(!"COMPLETED".equals(row.get("operationState")))complete=false;
  }
 }
 /** 用量可能是累计快照，取同一真实模型操作最后有usage的原帧，不把每个chunk重复相加。 */
 static ArrayList<Map<String,Object>> normalizeAgentUsage(List<Map<String,Object>> facts){var usages=new HashMap<Object,Map.Entry<Long,String>>();for(var row:facts){if(!"AGENT_STEP_MODEL".equals(row.get("usageSource"))||!(row.get("rawFrameJson") instanceof String raw))continue;JSONObject frame;try{frame=JSON.parseObject(raw);}catch(RuntimeException invalid){throw error("Agent模型原帧用量源损坏",409);}if(frame==null)throw error("Agent模型原帧用量源为空",409);JSONObject usage=frame.getJSONObject("usage");if(frame.containsKey("header")){var payload=frame.getJSONObject("payload");var container=payload==null?null:payload.getJSONObject("usage");usage=container==null?null:container.getJSONObject("text");}if(usage==null)continue;long seq=row.get("frameSeq") instanceof Number n?n.longValue():-1;if(seq<1)throw error("Agent模型原用量缺少帧序号",409);String encoded=usage.toJSONString(JSONWriter.Feature.WriteMapNullValue);var before=usages.get(row.get("operationId"));if(before!=null&&before.getKey()==seq&&!before.getValue().equals(encoded))throw error("Agent模型同一原帧用量冲突",409);if(before==null||seq>before.getKey())usages.put(row.get("operationId"),Map.entry(seq,encoded));}var result=new ArrayList<Map<String,Object>>();for(var row:facts){var value=new LinkedHashMap<String,Object>(row);if("AGENT_STEP_MODEL".equals(row.get("usageSource"))){var usage=usages.get(row.get("operationId"));value.put("usageJson",usage==null?(row.get("usageJson") instanceof String actual&&!actual.equals("null")?actual:null):usage.getValue());}result.add(value);}return result;}
 static JSONObject aggregate(List<Map<String,Object>> facts,boolean series){
  var total=new Totals();var daily=new TreeMap<LocalDate,Totals>();for(var row:facts){total.add(row);if(!(row.get("createTime") instanceof LocalDateTime time))throw error("正式消息缺少创建时间",409);LocalDate date=time.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZONE).toLocalDate();LocalDate billed=row.get("billingTime") instanceof LocalDateTime billing?billing.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZONE).toLocalDate():date;daily.computeIfAbsent(date,key->new Totals()).add(row,date.equals(billed));}
  if(!series)return JSONObject.of("totalChats",total.chats.size(),"totalUsers",total.users.size(),"totalTokens",total.complete?total.tokens:null,"totalMessages",total.messages.size(),"tokenUsageComplete",total.complete,"reportedTokens",total.tokens);
  var users=new JSONArray();var tokens=new JSONArray();var messages=new JSONArray();var average=new JSONArray();var incomplete=new JSONArray();
  daily.forEach((date,day)->{String value=date.toString();users.add(JSONObject.of("date",value,"count",day.users.size()));tokens.add(JSONObject.of("date",value,"count",day.complete?day.tokens:null));messages.add(JSONObject.of("date",value,"count",day.messages.size()));average.add(JSONObject.of("date",value,"count",day.chats.isEmpty()?0:day.messages.size()/day.chats.size()));if(!day.complete)incomplete.add(value);});
  return JSONObject.of("activityUser",users,"tokenUsed",tokens,"chatMessages",messages,"avgChatMessages",average,"tokenUsageComplete",total.complete,"incompleteTokenDates",incomplete);
 }
}
