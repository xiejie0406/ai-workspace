package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IUserAuthInfoService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.mixun.common.utils.IdCardUtils;
import com.ruoyi.mixun.model.UserAuthInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * 用户身份证认证信息Controller
 *
 * @author meiguang
 * @date 2021-11-04
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserAuthInfoController")
@RequestMapping("/mixun/admin/userAuthInfo")
public class UserAuthInfoController extends BaseController {

    @Autowired
    private IUserAuthInfoService userAuthInfoService;

    /**
     * 查询用户身份证认证信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserAuthInfo userAuthInfo) {
        startPage();
        List<UserAuthInfo> list = userAuthInfoService.selectUserAuthInfoList(userAuthInfo);
        list.forEach(s -> {
            s.setIdCardNo(IdCardUtils.blurIdCard(s.getIdCardNo()));
            s.setIdCardBackImg("");
            s.setIdCardFrontImg("");
            s.setVideoUrl("");
            s.setPictureUrl("");
        });
        return getDataTable(list);
    }

//    /**
//     * 导出用户身份证认证信息列表
//     */
//    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:export")
//    @Log(title = "用户身份证认证信息" , businessType = BusinessType.EXPORT)
//    @GetMapping("/export" )
//    public void export(jakarta.servlet.http.HttpServletResponse response, UserAuthInfo userAuthInfo) {
//        userAuthInfo.setSortBy_("id");
//        userAuthInfo.setSortord("desc");
//        List<UserAuthInfo> list = userAuthInfoService.selectUserAuthInfoList(userAuthInfo);
//        ExcelUtil<UserAuthInfo> util = new ExcelUtil<UserAuthInfo>(UserAuthInfo. class);
//
//        return util.exportExcel(list, "用户身份证认证信息数据" );
//    }

    /**
     * 获取用户身份证认证信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(userAuthInfoService.selectUserAuthInfoById(id));
    }

    /**
     * 新增用户身份证认证信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:add')")
    @Log(title = "用户身份证认证信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserAuthInfo userAuthInfo) {
        return toAjax(userAuthInfoService.insertUserAuthInfo(userAuthInfo));
    }

    /**
     * 修改用户身份证认证信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:edit')")
    @Log(title = "用户身份证认证信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserAuthInfo userAuthInfo) {
        return toAjax(userAuthInfoService.updateUserAuthInfo(userAuthInfo));
    }

    /**
     * 修改
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:edit')")
    @Log(title = "用户身份证认证信息", businessType = BusinessType.UPDATE)
    @PutMapping("/changeidCardAuditStatus")
    public AjaxResult changeidCardAuditStatus(@RequestBody UserAuthInfo userAuthInfo) {
        return toAjax(userAuthInfoService.updateUserAuthInfo(userAuthInfo));
    }

    /**
     * 修改
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:edit')")
    @Log(title = "用户身份证认证信息", businessType = BusinessType.UPDATE)
    @PutMapping("/changevideoAuditStatus")
    public AjaxResult changevideoAuditStatus(@RequestBody UserAuthInfo userAuthInfo) {
        return toAjax(userAuthInfoService.updateUserAuthInfo(userAuthInfo));
    }

    /**
     * 修改
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:edit')")
    @Log(title = "用户身份证认证信息", businessType = BusinessType.UPDATE)
    @PutMapping("/changepictureAuditStatus")
    public AjaxResult changepictureAuditStatus(@RequestBody UserAuthInfo userAuthInfo) {
        return toAjax(userAuthInfoService.updateUserAuthInfo(userAuthInfo));
    }

    /**
     * 删除用户身份证认证信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userAuthInfo:remove')")
    @Log(title = "用户身份证认证信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(userAuthInfoService.deleteUserAuthInfoByIds(ids));
    }
}
