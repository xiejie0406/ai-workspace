package com.ruoyi.paiflow.mapper;

import com.ruoyi.paiflow.domain.DatasetInfoRecord;
import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface DatasetInfoMapper {
 DatasetInfoRecord find(long id);
 DatasetInfoRecord lock(long id);
 List<DatasetInfoRecord> list(@Param("space")long space,@Param("owner")long owner);
 int insert(DatasetInfoRecord row);
 Map<String,Object> source(@Param("instance")String instance,@Param("uid")String uid,@Param("kind")String kind,@Param("legacyId")long legacyId);
 int insertSource(Map<String,Object> row);
 List<Map<String,Object>> bindings(long agent);
 int clearBindings(long agent);
 int bind(Map<String,Object> row);
}
