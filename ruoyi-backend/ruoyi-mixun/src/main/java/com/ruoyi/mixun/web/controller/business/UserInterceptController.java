package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IUserService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.web.utils.TokenUtil;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 登录信息Controller
 *
 * @author ruoyi
 * @date 2022-11-18
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserInterceptController")
@RequestMapping("/mixun/admin/userIntercept")
public class UserInterceptController extends BaseController
{
    private static final Set<Integer> BAN_DURATIONS = Set.of(1, 3, 7, 30, 180, 365, 730, 999);

    private boolean memberExists(Long uid) {
        return uid != null && uid > 0 && userService.selectUserByUserid(uid) != null;
    }

    @Autowired
    private IUserService userService;
    @Autowired
    private RedissonClient redissonClient;


    /**
     * 查询登录信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:list')")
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
    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:export')")
    @Log(title = "登录信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, User user)
    {
        List<User> list = userService.selectUserList(user);
        ExcelUtil<User> util = new ExcelUtil<User>(User.class);
        util.exportExcel(response, list, "登录信息数据");
    }


    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:query')")
    @GetMapping(value = "/{uid}")
    public AjaxResult getInfo(@PathVariable("uid") Long userid)
    {
        return AjaxResult.success(userService.selectUserByUserid(userid));
    }

    /**
     * 新增登录信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:add')")
    @Log(title = "登录信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody User user)
    {

        return toAjax(userService.insertUser(user));
    }

    /**
     * 强制退出接口
     */
    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:edit')")
    @Log(title = "登录信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Long uid)
    {
        if (!memberExists(uid)) return AjaxResult.error("会员不存在或UID无效");
        RBucket<String> bucket = redissonClient.getBucket(TokenUtil.getLoginUidCacheKey(uid));
        String token = bucket.get();
        if (token == null || token.isBlank()) return AjaxResult.error("会员当前无有效登录会话");
        RBucket<Long> tokenBucket = redissonClient.getBucket(TokenUtil.getTokenCacheKey(token));
        if (!uid.equals(tokenBucket.get())) return AjaxResult.error("会员会话已失效或不一致");
        if (!bucket.compareAndSet(token, null)) return AjaxResult.error("会员会话已变更，请刷新后重试");
        tokenBucket.delete();
        return AjaxResult.success();
    }

    /**
     * 禁止登录
     */
    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:remove')")
    @Log(title = "冻结信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{uid}/{radio}")
    public AjaxResult remove(@PathVariable Long uid,
                             @PathVariable Integer radio)
    {
        if (radio == null || !BAN_DURATIONS.contains(radio)) return AjaxResult.error("封号时长不在允许范围");
        if (!memberExists(uid)) return AjaxResult.error("会员不存在或UID无效");
        LocalDateTime localDateTime;
        if (radio==999){
            //拿到2050年的Date对象
            localDateTime = LocalDateTime.of(2050, 1, 1, 0, 0);
        }else {
            //拿到radio天后的LocalDateTime
            localDateTime = LocalDateTime.now().plusDays(radio);
        }
        return toAjax(userService.updateUserUnLockTime(uid,localDateTime));
    }


    @PreAuthorize("@ss.hasPermi('mixun:userIntercept:remove')")
    @Log(title = "冻结信息取消", businessType = BusinessType.DELETE)
    @DeleteMapping("cancel/{uid}")
    public AjaxResult forbiddenLoginCancel(@PathVariable Long uid)
    {
        if (!memberExists(uid)) return AjaxResult.error("会员不存在或UID无效");
        return toAjax(userService.updateUserUnLockStatus(uid));
    }
}
