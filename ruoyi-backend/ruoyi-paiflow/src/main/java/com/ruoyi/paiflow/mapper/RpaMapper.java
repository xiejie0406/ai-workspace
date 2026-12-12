package com.ruoyi.paiflow.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

public interface RpaMapper {
    Map<String,Object> find(@Param("id") long id);
    Map<String,Object> lock(@Param("id") long id);
    List<Map<String,Object>> list(@Param("space") long space,@Param("search") String search);
    int insert(Map<String,Object> row);
    int update(Map<String,Object> row);
    List<String> canvases(@Param("space") long space);
}
