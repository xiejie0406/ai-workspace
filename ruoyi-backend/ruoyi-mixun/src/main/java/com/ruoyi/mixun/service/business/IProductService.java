package com.ruoyi.mixun.service.business;

import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.dto.business.RechargeProductsReply;

import java.util.Set;

public interface IProductService {
    Product getProductByProductId(String productId);

    RechargeProductsReply listRechargeProducts();

    RechargeProductsReply listAppProduct(Long uid, CommonParam commonParam);
}
