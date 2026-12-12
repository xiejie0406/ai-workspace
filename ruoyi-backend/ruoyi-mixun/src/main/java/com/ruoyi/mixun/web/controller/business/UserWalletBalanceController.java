package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.admin.service.business.IUserWalletBalanceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.mixun.model.UserWalletBalance;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;


@com.ruoyi.mixun.integration.MixunEnabled
@RestController("mixun.admin.UserWalletBalanceController")
@RequestMapping("/mixun/admin/userWalletBalance")
public class UserWalletBalanceController extends BaseController
{
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;

    
    @PreAuthorize("@ss.hasPermi('mixun:userWalletBalance:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserWalletBalance userWalletBalance)
    {
        startPage();
        List<UserWalletBalance> list = userWalletBalanceService.selectUserWalletBalanceList(userWalletBalance);
        return getDataTable(list);
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:userWalletBalance:export')")
    @Log(title = "用户钱包", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, UserWalletBalance userWalletBalance)
    {
        List<UserWalletBalance> list = userWalletBalanceService.selectUserWalletBalanceList(userWalletBalance);
        ExcelUtil<UserWalletBalance> util = new ExcelUtil<UserWalletBalance>(UserWalletBalance.class);
        util.exportExcel(response, list, "用户钱包数据");
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:userWalletBalance:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(userWalletBalanceService.selectUserWalletBalanceById(id));
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:userWalletBalance:add')")
    @Log(title = "用户钱包", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserWalletBalance userWalletBalance)
    {
        return AjaxResult.error("资金记录不允许通用增改删，请使用模拟订单或模拟审核");
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:userWalletBalance:edit')")
    @Log(title = "用户钱包", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserWalletBalance userWalletBalance)
    {
        return AjaxResult.error("资金记录不允许通用增改删，请使用模拟订单或模拟审核");
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:userWalletBalance:remove')")
    @Log(title = "用户钱包", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return AjaxResult.error("资金记录不允许通用增改删，请使用模拟订单或模拟审核");
    }
}
