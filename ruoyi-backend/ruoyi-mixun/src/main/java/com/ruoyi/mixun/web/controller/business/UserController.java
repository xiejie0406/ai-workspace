package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.admin.service.business.IUserService;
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
 * 登录信息Controller
 *
 * @author ruoyi
 * @date 2022-11-18
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserController")
@RequestMapping("/mixun/admin/user")
public class UserController extends BaseController
{
    @Autowired
    private IUserService userService;

    /**
     * 查询登录信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:user:list')")
    @GetMapping("/list")
    public TableDataInfo list(User user)
    {
        startPage();
        List<User> list = userService.selectUserList(user);
        return getDataTable(list);
    }

    /**
     * 导出登录信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:user:export')")
    @Log(title = "登录信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, User user)
    {
        List<User> list = userService.selectUserList(user);
        ExcelUtil<User> util = new ExcelUtil<User>(User.class);
        util.exportExcel(response, list, "登录信息数据");
    }

    /**
     * 获取登录信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:user:query')")
    @GetMapping(value = "/{userid}")
    public AjaxResult getInfo(@PathVariable("userid") Long userid)
    {
        return AjaxResult.success(userService.selectUserByUserid(userid));
    }

    /**
     * 新增登录信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:user:add')")
    @Log(title = "登录信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody User user)
    {
        return toAjax(userService.insertUser(user));
    }

    /**
     * 修改登录信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:user:edit')")
    @Log(title = "登录信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody User user)
    {
        return toAjax(userService.updateUser(user));
    }

    /**
     * 删除登录信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:user:remove')")
    @Log(title = "登录信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{userids}")
    public AjaxResult remove(@PathVariable Long[] userids)
    {
        return toAjax(userService.deleteUserByUserids(userids));
    }
}
