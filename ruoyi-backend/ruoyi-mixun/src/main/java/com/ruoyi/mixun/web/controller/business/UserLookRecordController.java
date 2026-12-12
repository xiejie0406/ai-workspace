package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.model.UserLookRecord;
import com.ruoyi.mixun.admin.service.business.IUserLookRecordService;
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
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 查看用户Controller
 *
 * @author ruoyi
 * @date 2022-11-23
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserLookRecordController")
@RequestMapping("/mixun/admin/userLookRecord")
public class UserLookRecordController extends BaseController
{
    @Autowired
    private IUserLookRecordService userLookRecordService;

    /**
     * 查询查看用户列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userLookRecord:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserLookRecord userLookRecord)
    {
        startPage();
        List<UserLookRecord> list = userLookRecordService.selectUserLookRecordList(userLookRecord);
        return getDataTable(list);
    }

    /**
     * 导出查看用户列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userLookRecord:export')")
    @Log(title = "查看用户", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, UserLookRecord userLookRecord)
    {
        List<UserLookRecord> list = userLookRecordService.selectUserLookRecordList(userLookRecord);
        ExcelUtil<UserLookRecord> util = new ExcelUtil<UserLookRecord>(UserLookRecord.class);
        util.exportExcel(response, list, "查看用户数据");
    }

    /**
     * 获取查看用户详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userLookRecord:query')")
    @GetMapping(value = "/{bId}")
    public AjaxResult getInfo(@PathVariable("bId") Long bId)
    {
        return AjaxResult.success(userLookRecordService.selectUserLookRecordByBId(bId));
    }

    /**
     * 新增查看用户
     */
    @PreAuthorize("@ss.hasPermi('mixun:userLookRecord:add')")
    @Log(title = "查看用户", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserLookRecord userLookRecord)
    {
        return toAjax(userLookRecordService.insertUserLookRecord(userLookRecord));
    }

    /**
     * 修改查看用户
     */
    @PreAuthorize("@ss.hasPermi('mixun:userLookRecord:edit')")
    @Log(title = "查看用户", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserLookRecord userLookRecord)
    {
        return toAjax(userLookRecordService.updateUserLookRecord(userLookRecord));
    }

    /**
     * 删除查看用户
     */
    @PreAuthorize("@ss.hasPermi('mixun:userLookRecord:remove')")
    @Log(title = "查看用户", businessType = BusinessType.DELETE)
	@DeleteMapping("/{bIds}")
    public AjaxResult remove(@PathVariable Long[] bIds)
    {
        return toAjax(userLookRecordService.deleteUserLookRecordByBIds(bIds));
    }
}
