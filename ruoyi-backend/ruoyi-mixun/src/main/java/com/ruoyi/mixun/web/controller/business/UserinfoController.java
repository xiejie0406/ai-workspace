package com.ruoyi.mixun.web.controller.business;

import java.util.Date;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.admin.service.business.IMsgNotifyService;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.admin.service.business.IUserinfoService;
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
 * 个人信息Controller
 *
 * @author ruoyi
 * @date 2022-11-07
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserinfoController")
@RequestMapping("/mixun/admin/userinfo")
public class UserinfoController extends BaseController
{
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IMsgNotifyService msgNotifyService;

    private static final String USER_LOCK_MSG_NOTIFY_TITLE = "账号功能暂停通知";
    private static final String USER_UNLOCK_MSG_NOTIFY_TITLE = "账户已恢复正常";
    private static final String USER_LOCK_MSG_NOTIFY_CONTENT = "因您在平台发布的信息经核实存在__%s__问题，在您修改正确信息之前，平台将限制您的交友查询功能。给您造成不便，敬请谅解！";
    private static final String USER_UNLOCK_MSG_NOTIFY_CONTENT = "尊敬的用户，您在平台修改的资料已通过审核，现已恢复您的账户使用。我们将为您提供优质满意的服务，感谢您的支持！";


    /**
     * 查询个人信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userinfo:list')")
    @GetMapping("/list")
    public TableDataInfo list(Userinfo userinfo)
    {
        startPage();
        List<Userinfo> list = userinfoService.selectUserinfoList(userinfo);
        return getDataTable(list);
    }

    /**
     * 导出个人信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userinfo:export')")
    @Log(title = "个人信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, Userinfo userinfo)
    {
        List<Userinfo> list = userinfoService.selectUserinfoList(userinfo);
        ExcelUtil<Userinfo> util = new ExcelUtil<Userinfo>(Userinfo.class);
        util.exportExcel(response, list, "个人信息数据");
    }

    /**
     * 获取个人信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userinfo:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(userinfoService.selectUserinfoById(id));
    }

    /**
     * 新增个人信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userinfo:add')")
    @Log(title = "个人信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Userinfo userinfo)
    {
        return toAjax(userinfoService.insertUserinfo(userinfo));
    }

    /**
     * 修改个人信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userinfo:edit')")
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Userinfo userinfo)
    {
        Long id = userinfo.getId();
        String remark = userinfo.getRemark();
        Userinfo userinfoDb = userinfoService.selectUserinfoById(id);
        int i = userinfoService.updateUserinfo(userinfo);
        if(i > 0){
            if(!userinfoDb.getUserStatus().equals(userinfo.getUserStatus())){
                String title = userinfo.getUserStatus().equals(1) ? USER_UNLOCK_MSG_NOTIFY_TITLE: USER_LOCK_MSG_NOTIFY_TITLE;;
                String content = userinfo.getUserStatus().equals(1) ? USER_UNLOCK_MSG_NOTIFY_CONTENT : USER_LOCK_MSG_NOTIFY_CONTENT;
                content = String.format(content, remark);
                //消息通知
                MsgNotify msgNotify = new MsgNotify();
                msgNotify.setUid(userinfo.getUid());
                msgNotify.setTitle(title);
                msgNotify.setNotifyType(2);
                msgNotify.setMsgType(1);
                msgNotify.setContent(content);
                msgNotify.setCreateTime(new Date());
                msgNotifyService.insertMsgNotify(msgNotify);
            }
        }
        return toAjax(i);
    }

    /**
     * 删除个人信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userinfo:remove')")
    @Log(title = "个人信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{userids}")
    public AjaxResult remove(@PathVariable Long[] userids)
    {
        return toAjax(userinfoService.deleteUserinfoByUserids(userids));
    }
}
