package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IUserPunishService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.UserPunish;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * 处罚：用户登录、聊天、提现、设备、身份证Controller
 *
 * @author meiguang
 * @date 2021-10-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserPunishController")
@RequestMapping("/mixun/admin/punish")
public class UserPunishController extends BaseController {

    @Autowired
    private IUserPunishService userPunishService;

    /**
     * 查询处罚：用户登录、聊天、提现、设备、身份证列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:punish:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserPunish userPunish) {
        startPage();
        List<UserPunish> list = userPunishService.selectUserPunishList(userPunish);
        return getDataTable(list);
    }

    /**
     * 导出处罚：用户登录、聊天、提现、设备、身份证列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:punish:export')")
    @Log(title = "处罚：用户登录、聊天、提现、设备、身份证", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, UserPunish userPunish) {
        List<UserPunish> list = userPunishService.selectUserPunishList(userPunish);
        ExcelUtil<UserPunish> util = new ExcelUtil<UserPunish>(UserPunish.class);
        util.exportExcel(response, list, "处罚：用户登录、聊天、提现、设备、身份证数据");
    }

    /**
     * 获取处罚：用户登录、聊天、提现、设备、身份证详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:punish:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(userPunishService.selectUserPunishById(id));
    }

    /**
     * 新增处罚：用户登录、聊天、提现、设备、身份证
     */
    @PreAuthorize("@ss.hasPermi('mixun:punish:add')")
    @Log(title = "处罚：用户登录、聊天、提现、设备、身份证", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody UserPunish userPunish) {
        userPunish.setCreateBy(SecurityUtils.getLoginUser().getUser().getNickName());
        userPunish.setUpdateBy(SecurityUtils.getLoginUser().getUser().getNickName());
        return toAjax(userPunishService.insertUserPunish(userPunish));
    }

    /**
     * 修改处罚：用户登录、聊天、提现、设备、身份证
     */
    @PreAuthorize("@ss.hasPermi('mixun:punish:edit')")
    @Log(title = "处罚：用户登录、聊天、提现、设备、身份证", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserPunish userPunish) {
        userPunish.setUpdateBy(SecurityUtils.getLoginUser().getUser().getNickName());
        return toAjax(userPunishService.updateUserPunish(userPunish));
    }


    /**
     * 删除处罚：用户登录、聊天、提现、设备、身份证
     */
    @PreAuthorize("@ss.hasPermi('mixun:punish:remove')")
    @Log(title = "处罚：用户登录、聊天、提现、设备、身份证", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(userPunishService.deleteUserPunishByIds(ids));
    }
}
