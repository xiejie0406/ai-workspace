package com.ruoyi.mixun.web.controller.business;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.integration.MixunEnabled;
import com.ruoyi.mixun.model.AppSmsTestMobile;
import com.ruoyi.mixun.util.sms.AppSmsTestMobileService;
/** 原管理页缺少的后台接入，复用现有测试号码表和服务；不发真实短信。 */
@RestController("mixun.admin.smsTestMobileController") @MixunEnabled
@RequestMapping("/mixun/admin/smsTestMobile")
public class SmsTestMobileController extends BaseController {
    private final AppSmsTestMobileService service;
    public SmsTestMobileController(AppSmsTestMobileService service){this.service=service;}
    private QueryWrapper<AppSmsTestMobile> query(AppSmsTestMobile value){return new QueryWrapper<AppSmsTestMobile>().like(value.getMobile()!=null&&!value.getMobile().isBlank(),"mobile",value.getMobile());}
    @GetMapping("/list") @PreAuthorize("@ss.hasPermi('mixun:smsTestMobile:list')")
    public TableDataInfo list(AppSmsTestMobile value){startPage();return getDataTable(service.list(query(value)));}
    @GetMapping("/{id}") @PreAuthorize("@ss.hasPermi('mixun:smsTestMobile:query')")
    public AjaxResult getInfo(@PathVariable Long id){return success(service.getById(id));}
    @PostMapping @PreAuthorize("@ss.hasPermi('mixun:smsTestMobile:add')") @Log(title="测试手机号",businessType=BusinessType.INSERT)
    public AjaxResult add(@RequestBody AppSmsTestMobile value){validate(value);value.setId(null);return toAjax(service.save(value));}
    @PutMapping @PreAuthorize("@ss.hasPermi('mixun:smsTestMobile:edit')") @Log(title="测试手机号",businessType=BusinessType.UPDATE)
    public AjaxResult edit(@RequestBody AppSmsTestMobile value){validate(value);if(value.getId()==null)return error("缺少记录编号");return toAjax(service.updateById(value));}
    @DeleteMapping("/{ids}") @PreAuthorize("@ss.hasPermi('mixun:smsTestMobile:remove')") @Log(title="测试手机号",businessType=BusinessType.DELETE)
    public AjaxResult remove(@PathVariable Long[] ids){return toAjax(service.removeByIds(Arrays.asList(ids)));}
    @PostMapping("/export") @PreAuthorize("@ss.hasPermi('mixun:smsTestMobile:export')") @Log(title="测试手机号",businessType=BusinessType.EXPORT)
    public void export(HttpServletResponse response,AppSmsTestMobile value){List<AppSmsTestMobile> values=service.list(query(value));new ExcelUtil<>(AppSmsTestMobile.class).exportExcel(response,values,"测试手机号");}
    private void validate(AppSmsTestMobile value){if(value==null||value.getMobile()==null||value.getMobile().isBlank()||value.getMobile().length()>32)throw new IllegalArgumentException("请输入有效测试号码");}
}
