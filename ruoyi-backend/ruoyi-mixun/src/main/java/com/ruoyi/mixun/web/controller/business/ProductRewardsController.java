package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IProductRewardsService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.ProductRewards;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 打赏商品Controller
 * 
 * @author ruoyi
 * @date 2024-06-18
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.ProductRewardsController")
@RequestMapping("/mixun/admin/rewards")
public class ProductRewardsController extends BaseController
{
    @Autowired
    private IProductRewardsService productRewardsService;

    /**
     * 查询打赏商品列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:rewards:list')")
    @GetMapping("/list")
    public TableDataInfo list(ProductRewards productRewards)
    {
        startPage();
        List<ProductRewards> list = productRewardsService.selectProductRewardsList(productRewards);
        return getDataTable(list);
    }

    /**
     * 导出打赏商品列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:rewards:export')")
    @Log(title = "打赏商品", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, ProductRewards productRewards)
    {
        List<ProductRewards> list = productRewardsService.selectProductRewardsList(productRewards);
        ExcelUtil<ProductRewards> util = new ExcelUtil<ProductRewards>(ProductRewards.class);
        util.exportExcel(response, list, "打赏商品数据");
    }

    /**
     * 获取打赏商品详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:rewards:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(productRewardsService.selectProductRewardsById(id));
    }

    /**
     * 新增打赏商品
     */
    @PreAuthorize("@ss.hasPermi('mixun:rewards:add')")
    @Log(title = "打赏商品", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ProductRewards productRewards)
    {
        return toAjax(productRewardsService.insertProductRewards(productRewards));
    }

    /**
     * 修改打赏商品
     */
    @PreAuthorize("@ss.hasPermi('mixun:rewards:edit')")
    @Log(title = "打赏商品", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody ProductRewards productRewards)
    {
        return toAjax(productRewardsService.updateProductRewards(productRewards));
    }

    /**
     * 删除打赏商品
     */
    @PreAuthorize("@ss.hasPermi('mixun:rewards:remove')")
    @Log(title = "打赏商品", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(productRewardsService.deleteProductRewardsByIds(ids));
    }
}
