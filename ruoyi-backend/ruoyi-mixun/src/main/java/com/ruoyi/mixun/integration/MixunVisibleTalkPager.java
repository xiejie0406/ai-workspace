package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.mixun.exception.CustomException;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.function.Function;
/** 原排序候选有界扫描，先去重和授权，再切可见页；扫描限额不能伪装为末页。 */
public final class MixunVisibleTalkPager {
 public static final int CHUNK=100,MAX_SCAN=5000,MAX_PAGE=100,MAX_SIZE=50;
 private MixunVisibleTalkPager(){}
 public static void validate(Integer page,Integer size){
  if(page==null||size==null||page<1||page>MAX_PAGE||size<1||size>MAX_SIZE)throw new CustomException("分页范围无效：page须1至100，size须1至50");
 }
 public static List<NearbyTalk> page(Integer page,Integer size,BiFunction<Integer,Integer,List<NearbyTalk>> fetch,Predicate<NearbyTalk> visible){
  return visible(page,size,fetch,NearbyTalk::getId,visible);
 }
 public static <T> List<T> visible(Integer page,Integer size,BiFunction<Integer,Integer,List<T>> fetch,Function<T,?> key,Predicate<T> visible){
  validate(page,size);
  int skip=(page-1)*size,accepted=0,scanned=0;Set<Object> seen=new HashSet<>();List<T> result=new ArrayList<>();
  for(int candidatePage=1;scanned<MAX_SCAN;candidatePage++){
   List<T> rows=fetch.apply(candidatePage,CHUNK);
   if(rows==null)throw new CustomException("候选查询未返回有效结果");
   for(T talk:rows){
    if(++scanned>MAX_SCAN)throw new CustomException("当前条件达到5000条候选扫描上限，请缩小搜索范围后重试");
    if(talk==null||key.apply(talk)==null||!seen.add(key.apply(talk))||!visible.test(talk))continue;
    if(accepted++<skip)continue;result.add(talk);if(result.size()==size)return result;
   }
   if(rows.size()<CHUNK)return result;
  }
  throw new CustomException("当前条件达到5000条候选扫描上限，请缩小搜索范围后重试");
 }
}
