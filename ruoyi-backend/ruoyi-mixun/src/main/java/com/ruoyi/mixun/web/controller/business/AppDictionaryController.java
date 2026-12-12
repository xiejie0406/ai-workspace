package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IAppDictionaryService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.AppDictionary;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 平台字典配置Controller
 *
 * @author meiguang
 * @date 2021-08-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.AppDictionaryController")
@RequestMapping("/mixun/admin/appDictionary")
public class AppDictionaryController extends BaseController {
    @Autowired
    private IAppDictionaryService appDictionaryService;

    /**
     * 查询平台字典配置列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:list')")
    @GetMapping("/list")
    public TableDataInfo list(AppDictionary appDictionary) {
        startPage();
        List<AppDictionary> list = appDictionaryService.selectAppDictionaryList(appDictionary);
        return getDataTable(list);
    }

    /**
     * 导出平台字典配置列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:export')")
    @Log(title = "平台字典配置", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, AppDictionary appDictionary) {
        List<AppDictionary> list = appDictionaryService.selectAppDictionaryList(appDictionary);
        ExcelUtil<AppDictionary> util = new ExcelUtil<AppDictionary>(AppDictionary.class);
        util.exportExcel(response, list, "平台字典配置数据");
    }

    /**
     * 获取平台字典配置详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(appDictionaryService.selectAppDictionaryById(id));
    }

    /**
     * 新增平台字典配置
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:add')")
    @Log(title = "平台字典配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AppDictionary appDictionary) {
        return toAjax(appDictionaryService.insertAppDictionary(appDictionary));
    }

    /**
     * 修改平台字典配置
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:edit')")
    @Log(title = "平台字典配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AppDictionary appDictionary) {
        return toAjax(appDictionaryService.updateAppDictionary(appDictionary));
    }

    /**
     * 删除平台字典配置
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:remove')")
    @Log(title = "平台字典配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(appDictionaryService.deleteAppDictionaryByIds(ids));
    }

    /**
     * 刷新平台字典配置
     */
    @PreAuthorize("@ss.hasPermi('mixun:appDictionary:refreshCache')")
    @Log(title = "平台字典配置", businessType = BusinessType.CLEAN)
    @DeleteMapping("/refreshCache")
    public AjaxResult refreshCache() {
        appDictionaryService.refreshCache();
        return AjaxResult.success();
    }
}
