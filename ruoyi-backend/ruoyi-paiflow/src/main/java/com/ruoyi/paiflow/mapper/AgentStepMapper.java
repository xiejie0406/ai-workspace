package com.ruoyi.paiflow.mapper;
import java.util.*;
import org.apache.ibatis.annotations.*;
@Mapper
public interface AgentStepMapper {
 List<Map<String,Object>> list(@Param("operation")String operation);
 Map<String,Object> find(@Param("id")String id);
 int insert(@Param("r")Map<String,Object> row);
 int complete(@Param("id")String id,@Param("result")String result,@Param("proof")String proof);
 int unknown(@Param("id")String id,@Param("kind")String kind);
 int notDispatched(@Param("id")String id,@Param("proof")String proof);
 int stopped(@Param("id")String id,@Param("proof")String proof);
 List<Map<String,Object>> frames(@Param("id")String id);
 int frame(@Param("id")String id,@Param("seq")long seq,@Param("json")String json,@Param("hash")String hash);
 long modelCalls(@Param("run")String run,@Param("resource")String resource);
 List<Map<String,Object>> modelReservations(@Param("run")String run,@Param("resource")String resource);
 long capabilityCalls(@Param("run")String run,@Param("kind")String kind,@Param("resource")String resource);
}
