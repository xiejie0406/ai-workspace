package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IEnrollRecordService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.EnrollRecord;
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
@RestController("com.ruoyi.mixun.web.controller.business.EnrollRecordController")
@RequestMapping("/mixun/admin/enrollRecord")
public class EnrollRecordController extends BaseController {
    @Autowired
    private IEnrollRecordService enrollRecordService;

    /**
     * 查询任务完成记录列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:enrollRecord:list')")
    @GetMapping("/list")
    public TableDataInfo list(EnrollRecord enrollRecord) {
        startPage();
        List<EnrollRecord> list = enrollRecordService.selectEnrollRecordList(enrollRecord);
        return getDataTable(list);
    }

    /**
     * 导出任务完成记录列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:enrollRecord:export')")
    @Log(title = "任务完成记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, EnrollRecord enrollRecord) {
        List<EnrollRecord> list = enrollRecordService.selectEnrollRecordList(enrollRecord);
        ExcelUtil<EnrollRecord> util = new ExcelUtil<EnrollRecord>(EnrollRecord.class);
        util.exportExcel(response, list, "任务完成记录数据");
    }

    /**
     * 获取任务完成记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:enrollRecord:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(enrollRecordService.selectEnrollRecordById(id));
    }

    /**
     * 新增任务完成记录
     */
    @PreAuthorize("@ss.hasPermi('mixun:enrollRecord:add')")
    @Log(title = "任务完成记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody EnrollRecord enrollRecord) {
        return toAjax(enrollRecordService.insertEnrollRecord(enrollRecord));
    }

    /**
     * 修改任务完成记录
     */
    @PreAuthorize("@ss.hasPermi('mixun:enrollRecord:edit')")
    @Log(title = "任务完成记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody EnrollRecord enrollRecord) {
        return toAjax(enrollRecordService.updateEnrollRecord(enrollRecord));
    }

    /**
     * 删除任务完成记录
     */
    @PreAuthorize("@ss.hasPermi('mixun:enrollRecord:remove')")
    @Log(title = "任务完成记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(enrollRecordService.deleteEnrollRecordByIds(ids));
    }
}
