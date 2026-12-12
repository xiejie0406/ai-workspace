package com.ruoyi.mixun.service.business;

import com.ruoyi.mixun.model.UserAlipayBinding;
import com.ruoyi.mixun.dto.business.UserAlipayBindingDTO;

public interface UserAlipayBindingService {

    UserAlipayBindingDTO getBinding(Long uid);

    public UserAlipayBinding getByUid(Long uid);

    Boolean bind(Long uid, String alipayAccount, String realName);

}
