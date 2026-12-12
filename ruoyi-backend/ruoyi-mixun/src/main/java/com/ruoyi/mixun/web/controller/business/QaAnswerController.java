package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.admin.service.business.IQaAnswerService;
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
import com.ruoyi.mixun.model.QaAnswer;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 题目答案Controller
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.QaAnswerController")
@RequestMapping("/mixun/admin/qaAnswer")
public class QaAnswerController extends BaseController
{
    @Autowired
    private IQaAnswerService qaAnswerService;

    /**
     * 查询题目答案列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswer:list')")
    @GetMapping("/list")
    public TableDataInfo list(QaAnswer qaAnswer)
    {
        startPage();
        List<QaAnswer> list = qaAnswerService.selectQaAnswerList(qaAnswer);
        return getDataTable(list);
    }

    /**
     * 导出题目答案列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswer:export')")
    @Log(title = "题目答案", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, QaAnswer qaAnswer)
    {
        List<QaAnswer> list = qaAnswerService.selectQaAnswerList(qaAnswer);
        ExcelUtil<QaAnswer> util = new ExcelUtil<QaAnswer>(QaAnswer.class);
        util.exportExcel(response, list, "题目答案数据");
    }

    /**
     * 获取题目答案详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswer:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(qaAnswerService.selectQaAnswerById(id));
    }

    /**
     * 新增题目答案
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswer:add')")
    @Log(title = "题目答案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody QaAnswer qaAnswer)
    {
        return toAjax(qaAnswerService.insertQaAnswer(qaAnswer));
    }

    /**
     * 修改题目答案
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswer:edit')")
    @Log(title = "题目答案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody QaAnswer qaAnswer)
    {
        return toAjax(qaAnswerService.updateQaAnswer(qaAnswer));
    }

    /**
     * 删除题目答案
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaAnswer:remove')")
    @Log(title = "题目答案", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(qaAnswerService.deleteQaAnswerByIds(ids));
    }
}
