package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.admin.service.business.INearbyTalkCommentService;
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
import com.ruoyi.mixun.model.NearbyTalkComment;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 说说评论Controller
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.NearbyTalkCommentController")
@RequestMapping("/mixun/admin/nearbyTalkComment")
public class NearbyTalkCommentController extends BaseController
{
    @Autowired
    private INearbyTalkCommentService nearbyTalkCommentService;

    /**
     * 查询说说评论列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkComment:list')")
    @GetMapping("/list")
    public TableDataInfo list(NearbyTalkComment nearbyTalkComment)
    {
        startPage();
        List<NearbyTalkComment> list = nearbyTalkCommentService.selectNearbyTalkCommentList(nearbyTalkComment);
        return getDataTable(list);
    }

    /**
     * 导出说说评论列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkComment:export')")
    @Log(title = "说说评论", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, NearbyTalkComment nearbyTalkComment)
    {
        List<NearbyTalkComment> list = nearbyTalkCommentService.selectNearbyTalkCommentList(nearbyTalkComment);
        ExcelUtil<NearbyTalkComment> util = new ExcelUtil<NearbyTalkComment>(NearbyTalkComment.class);
        util.exportExcel(response, list, "说说评论数据");
    }

    /**
     * 获取说说评论详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkComment:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(nearbyTalkCommentService.selectNearbyTalkCommentById(id));
    }

    /**
     * 新增说说评论
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkComment:add')")
    @Log(title = "说说评论", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody NearbyTalkComment nearbyTalkComment)
    {
        return toAjax(nearbyTalkCommentService.insertNearbyTalkComment(nearbyTalkComment));
    }

    /**
     * 修改说说评论
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkComment:edit')")
    @Log(title = "说说评论", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody NearbyTalkComment nearbyTalkComment)
    {
        return toAjax(nearbyTalkCommentService.updateNearbyTalkComment(nearbyTalkComment));
    }

    /**
     * 删除说说评论
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkComment:remove')")
    @Log(title = "说说评论", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(nearbyTalkCommentService.deleteNearbyTalkCommentByIds(ids));
    }
}
