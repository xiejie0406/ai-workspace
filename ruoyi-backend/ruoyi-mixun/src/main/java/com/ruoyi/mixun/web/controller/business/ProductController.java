package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IProductService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.dto.ProductListDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * 平台充值商品配置（包括折扣阶梯商品）Controller
 *
 * @author meiguang
 * @date 2021-08-09
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.ProductController")
@RequestMapping("/mixun/admin/product")
public class ProductController extends BaseController {

    @Autowired
    private IProductService productService;

    /**
     * 查询平台充值商品配置（包括折扣阶梯商品）列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:product:list')")
    @GetMapping("/list")
    public TableDataInfo list(Product product) {
        startPage();
        List<ProductListDTO> list = productService.selectJoinList(product);
        return getDataTable(list);
    }

    /**
     * 导出平台充值商品配置（包括折扣阶梯商品）列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:product:export')")
    @Log(title = "平台充值商品配置（包括折扣阶梯商品）", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, Product product) {
        List<Product> list = productService.selectProductList(product);
        ExcelUtil<Product> util = new ExcelUtil<Product>(Product.class);
        util.exportExcel(response, list, "平台充值商品配置（包括折扣阶梯商品）数据");
    }

    /**
     * 获取平台充值商品配置（包括折扣阶梯商品）详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:product:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Integer id) {
        return AjaxResult.success(productService.selectProductById(id));
    }

    /**
     * 新增平台充值商品配置（包括折扣阶梯商品）
     */
    @PreAuthorize("@ss.hasPermi('mixun:product:add')")
    @Log(title = "平台充值商品配置（包括折扣阶梯商品）", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Product product) {
//        product.setCreateBy(SecurityUtils.getLoginUser().getUser().getNickName());
//        product.setUpdateBy(SecurityUtils.getLoginUser().getUser().getNickName());
        return toAjax(productService.insertProduct(product));
    }

//    /**
//     * 修改平台充值商品配置（包括折扣阶梯商品）
//     */
//    @PreAuthorize("@ss.hasPermi('mixun:product:edit")
//    @Log(title = "平台充值商品配置（包括折扣阶梯商品）" , businessType = BusinessType.UPDATE)
//    @PutMapping
//    public AjaxResult edit(@RequestBody Product product) {
//        product.setUpdateBy(SecurityUtils.getLoginUser().getUser().getNickName());
//        return toAjax(productService.updateProduct(product));
//    }

//    /**
//     * 修改
//     */
//    @PreAuthorize("@ss.hasPermi('mixun:product:edit")
//    @Log(title = "平台充值商品配置（包括折扣阶梯商品）", businessType = BusinessType.UPDATE)
//    @PutMapping("/changehaveFreeDiamond")
//    public AjaxResult changehaveFreeDiamond(@RequestBody Product product) {
//        product.setUpdateBy(SecurityUtils.getUsername());
//        return toAjax(productService.updateProduct(product));
//    }

    /**
     * 修改状态
     */
    @PreAuthorize("@ss.hasPermi('mixun:product:edit')")
    @Log(title = "平台充值商品配置（包括折扣阶梯商品）", businessType = BusinessType.UPDATE)
    @PutMapping("/changestatus")
    public AjaxResult changestatus(@RequestBody Product product) {
//        product.setCreatorId(SecurityUtils.getUsername());
        return toAjax(productService.updateProduct(product));
    }
//
//    /**
//     * 删除平台充值商品配置（包括折扣阶梯商品）
//     */
//    @PreAuthorize("@ss.hasPermi('mixun:product:remove")
//    @Log(title = "平台充值商品配置（包括折扣阶梯商品）" , businessType = BusinessType.DELETE)
//    @DeleteMapping("/{ids}" )
//    public AjaxResult remove(@PathVariable Integer[] ids) {
//        return toAjax(productService.deleteProductByIds(ids));
//    }
}
