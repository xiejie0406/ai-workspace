package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface BotAiTemplateMapper {List<Map<String,Object>> templates(@Param("code")String code,@Param("language")String language);}
