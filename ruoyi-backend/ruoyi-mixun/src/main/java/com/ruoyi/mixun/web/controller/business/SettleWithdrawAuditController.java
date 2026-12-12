package com.ruoyi.mixun.web.controller.business;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.admin.service.business.ISettleWithdrawAuditService;
import com.ruoyi.mixun.admin.service.business.IUserAlipayBindingService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.SettleWithdrawAudit;
import com.ruoyi.mixun.model.UserAlipayBinding;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Date;
import java.util.List;
import java.util.Objects;


@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("mixun.admin.SettleWithdrawAuditController")
@RequestMapping("/mixun/admin/audit")
public class SettleWithdrawAuditController extends BaseController
{
    @Autowired
    private ISettleWithdrawAuditService settleWithdrawAuditService;
    @Autowired
    private IUserAlipayBindingService userAlipayBindingService;

    
    @PreAuthorize("@ss.hasPermi('mixun:audit:list')")
    @GetMapping("/list")
    public TableDataInfo list(SettleWithdrawAudit settleWithdrawAudit)
    {
        startPage();
        List<SettleWithdrawAudit> list = settleWithdrawAuditService.selectSettleWithdrawAuditList(settleWithdrawAudit);
        return getDataTable(list);
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:audit:export')")
    @Log(title = "用户提现审核", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, SettleWithdrawAudit settleWithdrawAudit)
    {
        List<SettleWithdrawAudit> list = settleWithdrawAuditService.selectSettleWithdrawAuditList(settleWithdrawAudit);
        ExcelUtil<SettleWithdrawAudit> util = new ExcelUtil<SettleWithdrawAudit>(SettleWithdrawAudit.class);
        util.exportExcel(response, list, "用户提现审核数据");
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:audit:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(settleWithdrawAuditService.selectSettleWithdrawAuditById(id));
    }

        
    @PreAuthorize("@ss.hasPermi('mixun:audit:edit')")
    @Log(title = "用户提现审核", businessType = BusinessType.INSERT)
    @PostMapping("/handleWithdraw")
    public AjaxResult handleWithdraw(@RequestBody SettleWithdrawAudit settleWithdrawAudit) {
        mockWithdrawals.approve(settleWithdrawAudit == null ? null : settleWithdrawAudit.getId());
        return AjaxResult.success("模拟提现处理完成，无真实转账");
    }


    
    @PreAuthorize("@ss.hasPermi('mixun:audit:edit')")
    @Log(title = "用户提现审核", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SettleWithdrawAudit settleWithdrawAudit)
    {
        return AjaxResult.error("资金记录不允许通用增改删，请使用模拟订单或模拟审核");
    }

    
    @Log(title = "用户提现审核", businessType = BusinessType.OTHER)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return AjaxResult.error("资金记录不允许通用增改删，请使用模拟订单或模拟审核");
    }
    @Autowired private com.ruoyi.mixun.integration.MockWithdrawService mockWithdrawals;
}
