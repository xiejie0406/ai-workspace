package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IQaAnswerSheetService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.QaAnswerSheet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 用户答题卡Controller
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.QaAnswerSheetController")
@RequestMapping("/mixun/admin/qaAnswerSheet")
public class QaAnswerSheetController extends BaseController {
    @Autowired
    private IQaAnswerSheetService qaAnswerSheetService;

    /**
     * 查询用户答题卡列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswerSheet:list')")
    @GetMapping("/list")
    public TableDataInfo list(QaAnswerSheet qaAnswerSheet) {
        startPage();
        List<QaAnswerSheet> list = qaAnswerSheetService.selectQaAnswerSheetList(qaAnswerSheet);
        return getDataTable(list);
    }

    /**
     * 导出用户答题卡列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswerSheet:export')")
    @Log(title = "用户答题卡", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, QaAnswerSheet qaAnswerSheet) {
        List<QaAnswerSheet> list = qaAnswerSheetService.selectQaAnswerSheetList(qaAnswerSheet);
        ExcelUtil<QaAnswerSheet> util = new ExcelUtil<QaAnswerSheet>(QaAnswerSheet.class);
        util.exportExcel(response, list, "用户答题卡数据");
    }

    /**
     * 获取用户答题卡详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswerSheet:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(qaAnswerSheetService.selectQaAnswerSheetById(id));
    }

    /**
     * 新增用户答题卡
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswerSheet:add')")
    @Log(title = "用户答题卡", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody QaAnswerSheet qaAnswerSheet) {
        return toAjax(qaAnswerSheetService.insertQaAnswerSheet(qaAnswerSheet));
    }

    /**
     * 修改用户答题卡
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswerSheet:edit')")
    @Log(title = "用户答题卡", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody QaAnswerSheet qaAnswerSheet) {
        return toAjax(qaAnswerSheetService.updateQaAnswerSheet(qaAnswerSheet));
    }

    /**
     * 删除用户答题卡
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswerSheet:remove')")
    @Log(title = "用户答题卡", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(qaAnswerSheetService.deleteQaAnswerSheetByIds(ids));
    }
}
