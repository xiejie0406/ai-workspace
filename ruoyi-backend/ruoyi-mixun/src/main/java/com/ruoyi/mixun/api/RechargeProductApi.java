package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.dto.business.RechargeProductsReply;
import com.ruoyi.mixun.service.business.IEventTrackLogService;
import com.ruoyi.mixun.service.business.IProductService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.RechargeProductsRequest;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * @Author:
 * @Description: com.ruoyi.mixun.shortmovieapi.api.product
 * @Date: 2022/8/20 18:02
 */
@Api(tags = "充值商品api")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.RechargeProductApi")
@RequestMapping("/mixun/api/rechargeProduct")
@Slf4j
public class RechargeProductApi extends BaseApi {

    @Autowired
    IProductService productService;
    @Autowired
    private IUserService userService;
    @Autowired
    private IEventTrackLogService eventTrackLogService;

    @ApiOperation("商品列表")
    @PostMapping("/productList")
    public Result<RechargeProductsReply> listAppProduct(@RequestHeader Map<String, String> headers) {
        String token = getToken(headers);
        Long uid = userService.getUidByToken(token);
        CommonParam commonParam = getCommonParam(headers);

        eventTrackLogService.insert(uid, "product_list", EventTypeEnum.go_charge_page, commonParam);
        return Result.success(productService.listAppProduct(uid, commonParam));
    }
}
