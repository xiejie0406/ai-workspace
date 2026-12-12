package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IEventTrackLogService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.EventTrackLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 事件埋点数据Controller
 *
 * @author ruoyi
 * @date 2023-08-06
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.EventTrackLogController")
@RequestMapping("/mixun/admin/eventTrackLog")
public class EventTrackLogController extends BaseController {
    @Autowired
    private IEventTrackLogService eventTrackLogService;

    /**
     * 查询事件埋点数据列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:eventTrackLog:list')")
    @GetMapping("/list")
    public TableDataInfo list(EventTrackLog eventTrackLog) {
        startPage();
        List<EventTrackLog> list = eventTrackLogService.selectEventTrackLogList(eventTrackLog);
        return getDataTable(list);
    }

    /**
     * 导出事件埋点数据列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:eventTrackLog:export')")
    @Log(title = "事件埋点数据", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, EventTrackLog eventTrackLog) {
        List<EventTrackLog> list = eventTrackLogService.selectEventTrackLogList(eventTrackLog);
        ExcelUtil<EventTrackLog> util = new ExcelUtil<EventTrackLog>(EventTrackLog.class);
        util.exportExcel(response, list, "事件埋点数据数据");
    }

    /**
     * 获取事件埋点数据详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:eventTrackLog:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(eventTrackLogService.selectEventTrackLogById(id));
    }

    /**
     * 新增事件埋点数据
     */
    @PreAuthorize("@ss.hasPermi('mixun:eventTrackLog:add')")
    @Log(title = "事件埋点数据", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody EventTrackLog eventTrackLog) {
        return toAjax(eventTrackLogService.insertEventTrackLog(eventTrackLog));
    }

    /**
     * 修改事件埋点数据
     */
    @PreAuthorize("@ss.hasPermi('mixun:eventTrackLog:edit')")
    @Log(title = "事件埋点数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody EventTrackLog eventTrackLog) {
        return toAjax(eventTrackLogService.updateEventTrackLog(eventTrackLog));
    }

    /**
     * 删除事件埋点数据
     */
    @PreAuthorize("@ss.hasPermi('mixun:eventTrackLog:remove')")
    @Log(title = "事件埋点数据", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(eventTrackLogService.deleteEventTrackLogByIds(ids));
    }
}
