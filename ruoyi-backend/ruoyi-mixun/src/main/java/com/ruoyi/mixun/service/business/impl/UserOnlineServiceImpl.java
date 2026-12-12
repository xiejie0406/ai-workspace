package com.ruoyi.mixun.service.business.impl;
import com.ruoyi.mixun.service.business.IUserOnlineService;
import com.ruoyi.mixun.chat.websocket.MixunSocketHandler;
import org.springframework.stereotype.Service;
/** 保留旧在线查询接口；群、圈、附近均读取同一真实WS会话，不以HTTP活动缓存冒充在线。 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserOnlineServiceImpl")
public class UserOnlineServiceImpl implements IUserOnlineService {
 private final MixunSocketHandler presence;
 public UserOnlineServiceImpl(MixunSocketHandler presence){this.presence=presence;}
 @Override public Boolean isOnline(String uid){
  if(uid==null)return false;
  try{long value=Long.parseLong(uid);return value>0 && presence.isOnline(value);}
  catch(NumberFormatException invalid){return false;}
 }
}
