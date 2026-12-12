package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import java.awt.Image;
import java.awt.image.*;
import java.awt.geom.AffineTransform;
import java.io.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 保留原Console TTI及AITools Kolors正文；图片处理对应原ImageUtil/Hutool5.8.27的0.2缩放/JPEG输出。 */
final class OriginalSparkImageCodec {
 private OriginalSparkImageCodec(){}
 static JSONObject request(String protocol,String app,long owner,String prompt,int size){
  if(protocol==null||!Set.of("console-tti","aitools-kolors").contains(protocol)||app==null||!app.matches("[A-Za-z0-9_-]{1,128}")||owner<1||prompt==null||prompt.isBlank()||prompt.length()>2000)throw error("图片生成批准协议或正文无效",400);
  if(!Set.of(512,640,768,1024).contains(size))size=1024;
  var header=JSONObject.of("app_id",app,"uid",Long.toString(owner));
  var chat=JSONObject.of("domain","console-tti".equals(protocol)?"safecfa46":"xskolorss2b6","width",size,"height",size);
  var payload=JSONObject.of("message",JSONObject.of("text",JSONArray.of(JSONObject.of("role","user","content",prompt))));
  if("aitools-kolors".equals(protocol)){header.put("patch_id",JSONArray.of("0"));chat.putAll(JSONObject.of("seed",42,"num_inference_steps",20,"guidance_scale",5.0,"scheduler","Euler"));payload.put("negative_prompts",JSONObject.of("text","black and white"));}
  return JSONObject.of("header",header,"parameter",JSONObject.of("chat",chat),"payload",payload);
 }
 record ImageBytes(byte[] bytes,int width,int height){}
 static ImageBytes decode(JSONObject provider){
  try{
   var header=provider==null?null:provider.getJSONObject("header");if(header==null||!(header.get("code") instanceof Number)||header.getIntValue("code")!=0)throw error("图片供应商未返回真实成功回执",502);
   Object raw=provider.getJSONObject("payload").getJSONObject("choices").getJSONArray("text").getJSONObject(0).get("content");
   if(!(raw instanceof String encoded)||encoded.isBlank()||encoded.length()>2*1024*1024)throw error("图片回执编码为空或超过预算",502);
   byte[] bytes=Base64.getDecoder().decode(encoded);boolean png=bytes.length>12&&bytes[0]==(byte)137&&bytes[1]==80&&bytes[2]==78&&bytes[3]==71&&bytes[4]==13&&bytes[5]==10&&bytes[6]==26&&bytes[7]==10&&bytes.length>=20&&bytes[bytes.length-8]==73&&bytes[bytes.length-7]==69&&bytes[bytes.length-6]==78&&bytes[bytes.length-5]==68;
   boolean jpg=bytes.length>4&&bytes[0]==(byte)255&&bytes[1]==(byte)216&&bytes[2]==(byte)255&&bytes[bytes.length-2]==(byte)255&&bytes[bytes.length-1]==(byte)217;
   if(!png&&!jpg)throw error("图片回执不是完整PNG/JPEG",502);
   try(var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
    var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw error("图片回执无法解码",502);var reader=readers.next();BufferedImage source;
    try{reader.setInput(input,true,true);int width=reader.getWidth(0),height=reader.getHeight(0);if(width<5||height<5||width>4096||height>4096||(long)width*height>16_777_216)throw error("图片像素超过本次处理预算",413);source=reader.read(0);}finally{reader.dispose();}
    if(source==null)throw error("图片回执无法解码",502);
    Image scaled=source.getColorModel().hasAlpha()?new AffineTransformOp(AffineTransform.getScaleInstance(0.2,0.2),null).filter(source,null):source.getScaledInstance(source.getWidth()/5,source.getHeight()/5,Image.SCALE_SMOOTH);
    int w=scaled.getWidth(null),h=scaled.getHeight(null);var rgb=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);var graphics=rgb.createGraphics();try{graphics.drawImage(scaled,0,0,null);}finally{graphics.dispose();}
    var out=new ByteArrayOutputStream();try{if(!ImageIO.write(rgb,"jpeg",out))throw error("图片JPEG编码不可用",503);return new ImageBytes(out.toByteArray(),w,h);}finally{source.flush();scaled.flush();rgb.flush();}
   }
  }catch(com.ruoyi.common.exception.ServiceException e){throw e;}catch(IOException|RuntimeException e){throw error("图片供应商回执或编码无效",502);}
 }
}
