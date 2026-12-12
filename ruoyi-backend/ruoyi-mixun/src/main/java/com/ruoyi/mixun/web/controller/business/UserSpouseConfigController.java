package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.model.UserSpouseConfig;
import com.ruoyi.mixun.admin.service.business.IUserSpouseConfigService;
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
 * 条件Controller
 *
 * @author ruoyi
 * @date 2022-11-07
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserSpouseConfigController")
@RequestMapping("/mixun/admin/userSpouseConfig")
public class UserSpouseConfigController extends BaseController
{
    @Autowired
    private IUserSpouseConfigService userSpouseConfigService;

    /**
     * 查询条件列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userSpouseConfig:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserSpouseConfig userSpouseConfig)
    {
        startPage();
        List<UserSpouseConfig> list = userSpouseConfigService.selectUserSpouseConfigList(userSpouseConfig);
        return getDataTable(list);
    }

    /**
     * 导出条件列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userSpouseConfig:export')")
    @Log(title = "条件", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, UserSpouseConfig userSpouseConfig)
    {
        List<UserSpouseConfig> list = userSpouseConfigService.selectUserSpouseConfigList(userSpouseConfig);
        ExcelUtil<UserSpouseConfig> util = new ExcelUtil<UserSpouseConfig>(UserSpouseConfig.class);
        util.exportExcel(response, list, "条件数据");
    }

    /**
     * 获取条件详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userSpouseConfig:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(userSpouseConfigService.selectUserSpouseConfigById(id));
    }

    /**
     * 新增条件
     */
    @PreAuthorize("@ss.hasPermi('mixun:userSpouseConfig:add')")
    @Log(title = "条件", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserSpouseConfig userSpouseConfig)
    {
        return toAjax(userSpouseConfigService.insertUserSpouseConfig(userSpouseConfig));
    }

    /**
     * 修改条件
     */
    @PreAuthorize("@ss.hasPermi('mixun:userSpouseConfig:edit')")
    @Log(title = "条件", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserSpouseConfig userSpouseConfig)
    {
        return toAjax(userSpouseConfigService.updateUserSpouseConfig(userSpouseConfig));
    }

    /**
     * 删除条件
     */
    @PreAuthorize("@ss.hasPermi('mixun:userSpouseConfig:remove')")
    @Log(title = "条件", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(userSpouseConfigService.deleteUserSpouseConfigByIds(ids));
    }
}
