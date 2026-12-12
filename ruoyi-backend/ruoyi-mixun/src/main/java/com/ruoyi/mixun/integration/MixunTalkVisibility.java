package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.mixun.service.business.IFollowService;
import com.ruoyi.mixun.service.business.IUserinfoService;
import com.ruoyi.mixun.common.constant.RedisKeys;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.util.*;
/** 按当前会员统一判断说说可见性；不缓存跨会员授权结果。 */
@MixunEnabled @Component
public class MixunTalkVisibility {
 private final IFollowService follows; private final IUserinfoService profiles; private final RedissonClient redis;
 public MixunTalkVisibility(IFollowService follows,IUserinfoService profiles,RedissonClient redis){this.follows=follows;this.profiles=profiles;this.redis=redis;}
 private Set<String> ids(String value){
  if(value==null||value.isBlank())return Set.of();Set<String> ids=new HashSet<>();
  for(String id:value.replace("[","").replace("]","").replace("\"","").split(","))if(id.trim().matches("[0-9]+"))ids.add(id.trim());return ids;
 }
 public boolean canView(NearbyTalk talk,Long viewer){
  if(talk==null||viewer==null||talk.getUid()==null||Integer.valueOf(1).equals(talk.getDeleted()))return false;
  if(viewer.equals(talk.getUid()))return true;
  if(Integer.valueOf(0).equals(talk.getStatus())||Integer.valueOf(1).equals(talk.getOnlyOneself()))return false;
  String uid=viewer.toString();if(ids(talk.getNotAnyoneSee()).contains(uid))return false;
  if(talk.getAnyoneSee()!=null&&!talk.getAnyoneSee().isBlank()&&!ids(talk.getAnyoneSee()).contains(uid))return false;
  if(Integer.valueOf(1).equals(talk.getOnlyFans())&&follows.count(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.ruoyi.mixun.model.Follow>().eq("follow_user_id",talk.getUid()).eq("user_id",viewer))==0)return false;
  if(talk.getMemberLevel()!=null&&talk.getMemberLevel()>0){var p=profiles.selectByUid(viewer);if(p==null||p.getMemberLevel()==null||p.getMemberLevel()<talk.getMemberLevel())return false;}
  if(talk.getOnlyCircle()!=null&&!talk.getOnlyCircle().isBlank()&&!"0".equals(talk.getOnlyCircle().trim())){
   boolean member=false;for(int day=0;day<3&&!member;day++){
    var map=redis.<String,Set<String>>getMap(RedisKeys.CIRCLE_ID_USER_ID_BY_TAG_MAP+LocalDate.now().minusDays(day));
    for(String circle:ids(talk.getOnlyCircle())){Set<String> users=map.get(circle);if(users!=null&&users.contains(uid)){member=true;break;}}
   }if(!member)return false;
  }return true;
 }
}
