package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IUserEnrollService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.UserEnroll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 任务完成记录Controller
 *
 * @author ruoyi
 * @date 2023-03-22
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserEnrollController")
@RequestMapping("/mixun/admin/userEnroll")
public class UserEnrollController extends BaseController {
    @Autowired
    private IUserEnrollService userEnrollService;

    /**
     * 查询任务完成记录列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userEnroll:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserEnroll userEnroll) {
        startPage();
        List<UserEnroll> list = userEnrollService.selectUserEnrollList(userEnroll);
        return getDataTable(list);
    }

    /**
     * 导出任务完成记录列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userEnroll:export')")
    @Log(title = "任务完成记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, UserEnroll userEnroll) {
        List<UserEnroll> list = userEnrollService.selectUserEnrollList(userEnroll);
        ExcelUtil<UserEnroll> util = new ExcelUtil<UserEnroll>(UserEnroll.class);
        util.exportExcel(response, list, "任务完成记录数据");
    }

    /**
     * 获取任务完成记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userEnroll:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(userEnrollService.selectUserEnrollById(id));
    }

    /**
     * 新增任务完成记录
     */
    @PreAuthorize("@ss.hasPermi('mixun:userEnroll:add')")
    @Log(title = "任务完成记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserEnroll userEnroll) {
        return toAjax(userEnrollService.insertUserEnroll(userEnroll));
    }

    /**
     * 修改任务完成记录
     */
    @PreAuthorize("@ss.hasPermi('mixun:userEnroll:edit')")
    @Log(title = "任务完成记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserEnroll userEnroll) {
        return toAjax(userEnrollService.updateUserEnroll(userEnroll));
    }

    /**
     * 删除任务完成记录
     */
    @PreAuthorize("@ss.hasPermi('mixun:userEnroll:remove')")
    @Log(title = "任务完成记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(userEnrollService.deleteUserEnrollByIds(ids));
    }
}
