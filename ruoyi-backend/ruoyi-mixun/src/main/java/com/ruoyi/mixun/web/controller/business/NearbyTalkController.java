package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.admin.service.business.INearbyTalkService;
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
import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 附近说说Controller
 *
 * @author ruoyi
 * @date 2023-07-29
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.NearbyTalkController")
@RequestMapping("/mixun/admin/nearbyTalk")
public class NearbyTalkController extends BaseController
{
    @Autowired
    private INearbyTalkService nearbyTalkService;

    /**
     * 查询附近说说列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalk:list')")
    @GetMapping("/list")
    public TableDataInfo list(NearbyTalk nearbyTalk)
    {
        startPage();
        List<NearbyTalk> list = nearbyTalkService.selectNearbyTalkList(nearbyTalk);
        return getDataTable(list);
    }

    /**
     * 导出附近说说列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalk:export')")
    @Log(title = "附近说说", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, NearbyTalk nearbyTalk)
    {
        List<NearbyTalk> list = nearbyTalkService.selectNearbyTalkList(nearbyTalk);
        ExcelUtil<NearbyTalk> util = new ExcelUtil<NearbyTalk>(NearbyTalk.class);
        util.exportExcel(response, list, "附近说说数据");
    }

    /**
     * 获取附近说说详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalk:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(nearbyTalkService.selectNearbyTalkById(id));
    }

    /**
     * 新增附近说说
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalk:add')")
    @Log(title = "附近说说", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody NearbyTalk nearbyTalk)
    {
        return toAjax(nearbyTalkService.insertNearbyTalk(nearbyTalk));
    }

    /**
     * 修改附近说说
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalk:edit')")
    @Log(title = "附近说说", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody NearbyTalk nearbyTalk)
    {
        return toAjax(nearbyTalkService.updateNearbyTalk(nearbyTalk));
    }

    /**
     * 删除附近说说
     */
    @PreAuthorize("@ss.hasPermi('mixun:nearbyTalk:remove')")
    @Log(title = "附近说说", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(nearbyTalkService.deleteNearbyTalkByIds(ids));
    }
}
