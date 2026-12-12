package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原Java TTS的请求/UTF8分段/WAV拼接算法；只处理有界私有字节，不访问网络。 */
final class OriginalTtsAudio {
 private OriginalTtsAudio(){}
 static List<String> chunks(String text,int maximumBytes){
  if(text==null||text.isEmpty()||maximumBytes<4)throw error("语音文本或分段预算无效",422);
  byte[] bytes=text.getBytes(StandardCharsets.UTF_8);var result=new ArrayList<String>();
  for(int start=0;start<bytes.length;){int end=Math.min(start+maximumBytes,bytes.length);while(end<bytes.length&&(bytes[end]&0xc0)==0x80)end--;if(end<=start)throw error("语音分段边界无效",422);result.add(new String(bytes,start,end-start,StandardCharsets.UTF_8));start=end;}
  return List.copyOf(result);
 }
 static JSONObject smartRequest(String app,String text,String voice,int speed){
  return JSONObject.of("header",JSONObject.of("app_id",app,"status",2),"parameter",JSONObject.of("tts",JSONObject.of("vcn",voice,"speed",speed,"volume",50,"pitch",50,"bgs",0,"rhy",0,"reg",0,"rdn",0,"audio",JSONObject.of("encoding","lame","sample_rate",24000,"channels",1,"bit_depth",16,"frame_size",0))),"payload",JSONObject.of("text",JSONObject.of("encoding","utf8","compress","raw","format","plain","status",2,"seq",0,"text",Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8)))));
 }
 /** 原44字节PCM WAV合并；先验证每段头与格式，拒绝截断、异构格式或超预算。 */
 static byte[] mergeWav(List<byte[]> chunks,int maximum){
  if(chunks==null||chunks.isEmpty()||chunks.size()>128)throw error("语音分段数量无效",422);
  byte[] first=chunks.getFirst();long size=44;for(byte[] bytes:chunks){wav(bytes,maximum);if(!Arrays.equals(Arrays.copyOfRange(first,20,36),Arrays.copyOfRange(bytes,20,36)))throw error("语音分段格式不一致",422);size+=bytes.length-44;if(size>maximum)throw error("合成音频超过批准预算",413);}
  var result=new ByteArrayOutputStream((int)size);result.writeBytes(Arrays.copyOf(first,44));for(byte[] bytes:chunks)result.write(bytes,44,bytes.length-44);byte[] output=result.toByteArray();ByteBuffer.wrap(output).order(ByteOrder.LITTLE_ENDIAN).putInt(4,output.length-8).putInt(40,output.length-44);return output;
 }
 static void wav(byte[] b,int maximum){
  if(b==null||b.length<46||b.length>maximum||!ascii(b,0,"RIFF")||!ascii(b,8,"WAVEfmt ")||!ascii(b,36,"data"))throw error("供应商音频不是原支持的完整PCM WAV",422);
  var view=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);int channels=Short.toUnsignedInt(view.getShort(22)),bits=Short.toUnsignedInt(view.getShort(34)),block=Short.toUnsignedInt(view.getShort(32)),rate=view.getInt(24);
  if(view.getInt(4)!=b.length-8||view.getInt(16)!=16||view.getShort(20)!=1||channels<1||channels>2||bits!=16||rate<8000||rate>96000||block!=channels*2||view.getInt(28)!=rate*block||view.getInt(40)!=b.length-44||(b.length-44)%block!=0)throw error("供应商WAV长度或PCM格式无效",422);
 }
 static void mp3(byte[] b,int maximum){if(b==null||b.length<4||b.length>maximum||!(ascii(b,0,"ID3")||(b[0]&255)==255&&(b[1]&224)==224))throw error("供应商音频不是原支持的MP3",422);}
 private static boolean ascii(byte[] bytes,int offset,String value){byte[] expected=value.getBytes(StandardCharsets.US_ASCII);return offset+expected.length<=bytes.length&&Arrays.equals(bytes,offset,offset+expected.length,expected,0,expected.length);}
}
