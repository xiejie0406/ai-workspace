package com.ruoyi.mixun.service.business;


import com.ruoyi.mixun.dto.business.AppleLoginReply;
import com.ruoyi.mixun.dto.business.AppleReply;
import com.ruoyi.mixun.dto.business.AppleSessionKeyDTO;
import com.ruoyi.mixun.vo.business.ApplePayParamRequest;

public interface IAppleService {
    AppleSessionKeyDTO appleLogin(AppleLoginReply appleLoginReply);

    AppleReply sendHttpsCoon(ApplePayParamRequest applePayRequest);
}
