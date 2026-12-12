package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserPunish;
import com.ruoyi.mixun.dto.business.UserPunishDTO;

import java.util.List;

public interface UserPunishService extends IService<UserPunish> {

    public UserPunish getRecordByEntity(UserPunish userPunish);
    public UserPunishDTO getRecordByUid(Long uid);
    public List<UserPunishDTO> getRecordByUids(List<Long> uids);
    /**
     * 用户是否有登录的处罚记录
     * @param uid
     * @return
     */
    UserPunishDTO getLoginForbiddenRecord(Long uid);

    UserPunishDTO getDeviceForbiddenRecord(String deviceId, String packageName);

    UserPunishDTO getChatForbiddenRecord(Long uid);

    UserPunishDTO getWithdrawForbiddenRecord(Long uid);

    public Boolean enableLogin(Long uid);

     List<UserPunish> listAllRecordByUid(Long uid);
}
