package com.ruoyi.paiflow.service;
import java.util.List;
/** 原助手辅助响应字段。 */
public class BotGenerationDTO {
 private String botName;public String getBotName(){return botName;}public void setBotName(String value){botName=value;}
 private String botDesc;public String getBotDesc(){return botDesc;}public void setBotDesc(String value){botDesc=value;}
 private Integer botType;public Integer getBotType(){return botType;}public void setBotType(Integer value){botType=value;}
 private Integer promptType;public Integer getPromptType(){return promptType;}public void setPromptType(Integer value){promptType=value;}
 private Integer supportContext;public Integer getSupportContext(){return supportContext;}public void setSupportContext(Integer value){supportContext=value;}
 private Integer supportSystem;public Integer getSupportSystem(){return supportSystem;}public void setSupportSystem(Integer value){supportSystem=value;}
 private Integer version;public Integer getVersion(){return version;}public void setVersion(Integer value){version=value;}
 private Integer botStatus;public Integer getBotStatus(){return botStatus;}public void setBotStatus(Integer value){botStatus=value;}
 private List<PromptStructDTO> promptStructList;public List<PromptStructDTO> getPromptStructList(){return promptStructList;}public void setPromptStructList(List<PromptStructDTO> value){promptStructList=value;}
 private List<String> inputExample;public List<String> getInputExample(){return inputExample;}public void setInputExample(List<String> value){inputExample=value;}
 private String avatarGenerationStatus,avatarRunId;public String getAvatarGenerationStatus(){return avatarGenerationStatus;}public void setAvatarGenerationStatus(String v){avatarGenerationStatus=v;}public String getAvatarRunId(){return avatarRunId;}public void setAvatarRunId(String v){avatarRunId=v;}
 private String avatar;public String getAvatar(){return avatar;}public void setAvatar(String value){avatar=value;}
}
