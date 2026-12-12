package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.INearbyTalkLikeShareService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 点赞分享Controller
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.NearbyTalkLikeShareController")
@RequestMapping("/mixun/admin/nearbyTalkLikeShare")
public class NearbyTalkLikeShareController extends BaseController {
    @Autowired
    private INearbyTalkLikeShareService nearbyTalkLikeShareService;

    /**
     * 查询点赞分享列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkLikeShare:list')")
    @GetMapping("/list")
    public TableDataInfo list(NearbyTalkLikeShare nearbyTalkLikeShare) {
        startPage();
        List<NearbyTalkLikeShare> list = nearbyTalkLikeShareService.selectNearbyTalkLikeShareList(nearbyTalkLikeShare);
        return getDataTable(list);
    }

    /**
     * 导出点赞分享列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkLikeShare:export')")
    @Log(title = "点赞分享", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, NearbyTalkLikeShare nearbyTalkLikeShare) {
        List<NearbyTalkLikeShare> list = nearbyTalkLikeShareService.selectNearbyTalkLikeShareList(nearbyTalkLikeShare);
        ExcelUtil<NearbyTalkLikeShare> util = new ExcelUtil<NearbyTalkLikeShare>(NearbyTalkLikeShare.class);
        util.exportExcel(response, list, "点赞分享数据");
    }

    /**
     * 获取点赞分享详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkLikeShare:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(nearbyTalkLikeShareService.selectNearbyTalkLikeShareById(id));
    }

    /**
     * 新增点赞分享
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkLikeShare:add')")
    @Log(title = "点赞分享", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody NearbyTalkLikeShare nearbyTalkLikeShare) {
        return toAjax(nearbyTalkLikeShareService.insertNearbyTalkLikeShare(nearbyTalkLikeShare));
    }

    /**
     * 修改点赞分享
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkLikeShare:edit')")
    @Log(title = "点赞分享", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody NearbyTalkLikeShare nearbyTalkLikeShare) {
        return toAjax(nearbyTalkLikeShareService.updateNearbyTalkLikeShare(nearbyTalkLikeShare));
    }

    /**
     * 删除点赞分享
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalkLikeShare:remove')")
    @Log(title = "点赞分享", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(nearbyTalkLikeShareService.deleteNearbyTalkLikeShareByIds(ids));
    }
}
