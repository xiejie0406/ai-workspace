package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IRechargeOrderService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.dto.RechargeOrderCountDto;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;



@com.ruoyi.mixun.integration.MixunEnabled
@RestController("mixun.admin.RechargeOrderController")
@RequestMapping("/mixun/admin/rechargeOrder")
public class RechargeOrderController extends BaseController {

    @Autowired
    private IRechargeOrderService productOrderService;

    
    @PreAuthorize("@ss.hasPermi('mixun:productOrder:list')")
    @GetMapping("/list")
    public TableDataInfo list(RechargeOrder rechargeOrder) {
        startPage();
        List<RechargeOrder> list = productOrderService.selectRechargeOrderList(rechargeOrder);
        return getDataTable(list);
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:productOrder:export')")
    @Log(title = "用户充值记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, RechargeOrder productOrder) {
        List<RechargeOrder> list = productOrderService.selectRechargeOrderList(productOrder);
        ExcelUtil<RechargeOrder> util = new ExcelUtil<RechargeOrder>(RechargeOrder.class);
        util.exportExcel(response, list, "用户充值记录数据");
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:productOrder:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(productOrderService.selectRechargeOrderById(id));
    }
}
