package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserAuthInfo;

import java.util.List;

public interface UserAuthInfoService extends IService<UserAuthInfo> {

    UserAuthInfo getUserAuthInfo(Long uid);

    List<UserAuthInfo> listUserAuthInfoByIdCardNo(String idCardNo);

    void validateIdCardNo(Long uid, String idCardNo, Boolean checkIdCardExists);

    Boolean authByRealName(Long uid, String realName, String idCardNo, String mobile) throws Exception;

    boolean isRealNameAuthAvailable();

    Boolean authByIdCard(Long uid, String idCardFrontImgUrl, String idCardBackImgUrl, Integer type);

}
