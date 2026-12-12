package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IUserAlipayBindingService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.UserAlipayBinding;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 用户支付宝绑定数据Controller
 *
 * @author ruoyi
 * @date 2023-03-30
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserAlipayBindingController")
@RequestMapping("/mixun/admin/userAlipayBinding")
public class UserAlipayBindingController extends BaseController {
    @Autowired
    private IUserAlipayBindingService userAlipayBindingService;

    /**
     * 查询用户支付宝绑定数据列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAlipayBinding:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserAlipayBinding userAlipayBinding) {
        startPage();
        List<UserAlipayBinding> list = userAlipayBindingService.selectUserAlipayBindingList(userAlipayBinding);
        return getDataTable(list);
    }

    /**
     * 导出用户支付宝绑定数据列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAlipayBinding:export')")
    @Log(title = "用户支付宝绑定数据", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, UserAlipayBinding userAlipayBinding) {
        List<UserAlipayBinding> list = userAlipayBindingService.selectUserAlipayBindingList(userAlipayBinding);
        ExcelUtil<UserAlipayBinding> util = new ExcelUtil<UserAlipayBinding>(UserAlipayBinding.class);
        util.exportExcel(response, list, "用户支付宝绑定数据数据");
    }

    /**
     * 获取用户支付宝绑定数据详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAlipayBinding:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(userAlipayBindingService.selectUserAlipayBindingById(id));
    }

    /**
     * 新增用户支付宝绑定数据
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAlipayBinding:add')")
    @Log(title = "用户支付宝绑定数据", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserAlipayBinding userAlipayBinding) {
        return toAjax(userAlipayBindingService.insertUserAlipayBinding(userAlipayBinding));
    }

    /**
     * 修改用户支付宝绑定数据
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAlipayBinding:edit')")
    @Log(title = "用户支付宝绑定数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserAlipayBinding userAlipayBinding) {
        return toAjax(userAlipayBindingService.updateUserAlipayBinding(userAlipayBinding));
    }

    /**
     * 删除用户支付宝绑定数据
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAlipayBinding:remove')")
    @Log(title = "用户支付宝绑定数据", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(userAlipayBindingService.deleteUserAlipayBindingByIds(ids));
    }
}
