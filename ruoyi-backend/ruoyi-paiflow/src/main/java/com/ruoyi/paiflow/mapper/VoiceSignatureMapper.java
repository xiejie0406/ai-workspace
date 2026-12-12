package com.ruoyi.paiflow.mapper;
import java.util.*;import org.apache.ibatis.annotations.Param;
public interface VoiceSignatureMapper {Map<String,Object> request(@Param("space")long space,@Param("owner")long owner,@Param("key")String key);long issuedToday(@Param("space")long space,@Param("owner")long owner);int insert(Map<String,Object> row);}
