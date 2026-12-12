package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IQaQuestionService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.QaQuestion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 问答题目Controller
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.QaQuestionController")
@RequestMapping("/mixun/admin/qaQuestion")
public class QaQuestionController extends BaseController {
    @Autowired
    private IQaQuestionService qaQuestionService;

    /**
     * 查询问答题目列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaQuestion:list')")
    @GetMapping("/list")
    public TableDataInfo list(QaQuestion qaQuestion) {
        startPage();
        List<QaQuestion> list = qaQuestionService.selectQaQuestionList(qaQuestion);
        return getDataTable(list);
    }

    /**
     * 导出问答题目列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaQuestion:export')")
    @Log(title = "问答题目", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, QaQuestion qaQuestion) {
        List<QaQuestion> list = qaQuestionService.selectQaQuestionList(qaQuestion);
        ExcelUtil<QaQuestion> util = new ExcelUtil<QaQuestion>(QaQuestion.class);
        util.exportExcel(response, list, "问答题目数据");
    }

    /**
     * 获取问答题目详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaQuestion:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(qaQuestionService.selectQaQuestionById(id));
    }

    /**
     * 新增问答题目
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaQuestion:add')")
    @Log(title = "问答题目", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody QaQuestion qaQuestion) {
        return toAjax(qaQuestionService.insertQaQuestion(qaQuestion));
    }

    /**
     * 修改问答题目
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaQuestion:edit')")
    @Log(title = "问答题目", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody QaQuestion qaQuestion) {
        return toAjax(qaQuestionService.updateQaQuestion(qaQuestion));
    }

    /**
     * 删除问答题目
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaQuestion:remove')")
    @Log(title = "问答题目", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(qaQuestionService.deleteQaQuestionByIds(ids));
    }
}
