package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import java.math.BigDecimal;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 原_StreamResponse的整数转换与有界公开原帧；保留实际JSON值，不改写供应商回执。 */
final class RpaFramePolicy {
 private RpaFramePolicy(){}
 static int code(JSONObject frame){Object raw=frame==null?null:frame.get("code");try{
  if(raw instanceof Boolean value)return value?1:0;
  if(raw instanceof Number value)return new BigDecimal(value.toString()).intValueExact();
  if(raw instanceof String value){String number=value.strip();if(!number.matches("[+-]?[0-9](?:_?[0-9])*(?:\\.[0-9](?:_?[0-9])*)?"))throw new IllegalArgumentException();return new BigDecimal(number.replace("_","")).intValueExact();}
 }catch(ArithmeticException|IllegalArgumentException invalid){throw error("RPA原错误码不是有界无损整数",502);}throw error("RPA原帧缺少整数错误码",502);}
 static void validate(JSONObject frame,String operation){code(frame);if(!(frame.get("message") instanceof String)||frame.containsKey("sid")&&(!(frame.get("sid") instanceof String sid)||!sid.isEmpty()&&!sid.equals(operation))||frame.get("data")!=null&&!(frame.get("data") instanceof JSONObject))throw error("RPA原帧格式或请求标识无效",502);RunJsonBoundary.checkSchemaAware(frame,262144);}
}
