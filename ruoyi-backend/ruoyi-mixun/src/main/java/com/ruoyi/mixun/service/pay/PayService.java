package com.ruoyi.mixun.service.pay;

import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.service.pay.dto.OrderQueryDto;

public interface PayService {


    public String createOrder(RechargeOrder rechargeOrder, Integer platType, CommonParam commonParam, Integer rechargeOsType);

}
