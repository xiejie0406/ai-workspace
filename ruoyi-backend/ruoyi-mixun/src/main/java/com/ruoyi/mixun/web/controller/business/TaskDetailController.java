package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.ITaskDetailService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.TaskDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * lyjController
 *
 * @author ruoyi
 * @date 2023-03-22
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.TaskDetailController")
@RequestMapping("/mixun/admin/taskDetail")
public class TaskDetailController extends BaseController {
    @Autowired
    private ITaskDetailService taskDetailService;

    /**
     * 查询lyj列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:taskDetail:list')")
    @GetMapping("/list")
    public TableDataInfo list(TaskDetail taskDetail) {
        startPage();
        List<TaskDetail> list = taskDetailService.selectTaskDetailList(taskDetail);
        return getDataTable(list);
    }

    /**
     * 导出lyj列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:taskDetail:export')")
    @Log(title = "lyj", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TaskDetail taskDetail) {
        List<TaskDetail> list = taskDetailService.selectTaskDetailList(taskDetail);
        ExcelUtil<TaskDetail> util = new ExcelUtil<TaskDetail>(TaskDetail.class);
        util.exportExcel(response, list, "lyj数据");
    }

    /**
     * 获取lyj详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:taskDetail:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(taskDetailService.selectTaskDetailById(id));
    }

    /**
     * 新增lyj
     */
    @PreAuthorize("@ss.hasPermi('mixun:taskDetail:add')")
    @Log(title = "lyj", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody TaskDetail taskDetail) {
        return toAjax(taskDetailService.insertTaskDetail(taskDetail));
    }

    /**
     * 修改lyj
     */
    @PreAuthorize("@ss.hasPermi('mixun:taskDetail:edit')")
    @Log(title = "lyj", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody TaskDetail taskDetail) {
        taskDetail.setCreateBy(SecurityUtils.getLoginUser().getUser().getNickName());
        taskDetail.setUpdateBy(SecurityUtils.getLoginUser().getUser().getNickName());
        return toAjax(taskDetailService.updateTaskDetail(taskDetail));
    }

    /**
     * 删除lyj
     */
    @PreAuthorize("@ss.hasPermi('mixun:taskDetail:remove')")
    @Log(title = "lyj", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(taskDetailService.deleteTaskDetailByIds(ids));
    }
}
