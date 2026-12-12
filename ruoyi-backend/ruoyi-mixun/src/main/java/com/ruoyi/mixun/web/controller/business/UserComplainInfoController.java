package com.ruoyi.mixun.web.controller.business;

import cn.hutool.core.collection.CollUtil;
import com.ruoyi.mixun.admin.service.business.IMsgNotifyService;
import com.ruoyi.mixun.admin.service.business.IUserComplainInfoService;
import com.ruoyi.mixun.admin.service.business.IUserinfoService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.UserComplainInfo;
import com.ruoyi.mixun.model.Userinfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.Objects;


/**
 * 用户举报他人信息Controller
 *
 * @author meiguang
 * @date 2021-10-27
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.UserComplainInfoController")
@RequestMapping("/mixun/admin/userComplainInfo")
public class UserComplainInfoController extends BaseController {

    private static final String USER_LOCK_MSG_NOTIFY_TITLE = "账号功能暂停通知";
    private static final String USER_LOCK_MSG_NOTIFY_CONTENT = "因您在平台发布的信息经核实存在__%s__问题，在您修改正确信息之前，平台将限制您的交友查询功能。给您造成不便，敬请谅解！";

    private static final String USER_COMPLAIN_MSG_NOTIFY_TITLE = "举报消息反馈";
    private static final String USER_COMPLAIN_MSG_NOTIFY_CONTENT = "尊敬的用户，您举报的用户__%S__已被平台限制使用，平台将对该用户信息进行审核，如确认违规，将冻结该用户。净化网络空间，保证平台优质服务，感谢您的支持！";


    @Autowired
    private IUserComplainInfoService userComplainInfoService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IMsgNotifyService msgNotifyService;

    /**
     * 查询用户举报他人信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userComplainInfo:list')")
    @GetMapping("/list")
    public TableDataInfo list(UserComplainInfo userComplainInfo) {
        startPage();
        List<UserComplainInfo> list = userComplainInfoService.selectUserComplainInfoList(userComplainInfo);
        return getDataTable(list);
    }

    /**
     * 导出用户举报他人信息列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:userComplainInfo:export')")
    @Log(title = "用户举报他人信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, UserComplainInfo userComplainInfo) {

        List<UserComplainInfo> list = userComplainInfoService.selectUserComplainInfoList(userComplainInfo);
        ExcelUtil<UserComplainInfo> util = new ExcelUtil<UserComplainInfo>(UserComplainInfo.class);
        util.exportExcel(response, list, "用户举报他人信息数据");
    }


    @PreAuthorize("@ss.hasPermi('mixun:userComplainInfo:edit')")
    @Log(title = "处理举报", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody UserComplainInfo userComplainInfo) {
        Long id = userComplainInfo.getId();
        UserComplainInfo userComplainInfoDb = userComplainInfoService.selectUserComplainInfoById(id);
        String detail = userComplainInfoDb.getDetail();
        int i = userComplainInfoService.updateUserComplainInfo(userComplainInfo);
        if (i > 0) {
            Integer status = userComplainInfoDb.getStatus();
            if (status.equals(1)) {
                Integer complainType = userComplainInfoDb.getComplainType();
                if (Objects.nonNull(complainType) && complainType.equals(0)){
                    //举报用户
                    Userinfo userinfoNew = new Userinfo();
                    userinfoNew.setUid(userComplainInfoDb.getReportedUid());
                    List<Userinfo> userinfos = userinfoService.selectUserinfoList(userinfoNew);
                    if (CollUtil.isNotEmpty(userinfos)) {
                        Userinfo userinfo1 = userinfos.get(0);
                        userinfo1.setUserStatus(0);
                        int i1 = userinfoService.updateUserinfo(userinfo1);
                        if (i1 > 0) {
                            //消息通知
                            String titleReported = USER_LOCK_MSG_NOTIFY_TITLE;
                            ;
                            String contentReported = USER_LOCK_MSG_NOTIFY_CONTENT;
                            contentReported = String.format(contentReported, detail);
                            //消息通知
                            MsgNotify msgNotifyReported = new MsgNotify();
                            msgNotifyReported.setUid(userComplainInfoDb.getReportedUid());
                            msgNotifyReported.setTitle(titleReported);
                            msgNotifyReported.setNotifyType(2);
                            msgNotifyReported.setMsgType(1);
                            msgNotifyReported.setContent(contentReported);
                            msgNotifyReported.setCreateTime(new Date());
                            msgNotifyService.insertMsgNotify(msgNotifyReported);

                            String title = USER_COMPLAIN_MSG_NOTIFY_TITLE;

                            String content = String.format(USER_COMPLAIN_MSG_NOTIFY_CONTENT, userinfo1.getNickname());
                            //消息通知
                            MsgNotify msgNotify = new MsgNotify();
                            msgNotify.setUid(userComplainInfoDb.getUid());
                            msgNotify.setTitle(title);
                            msgNotify.setNotifyType(2);
                            msgNotify.setMsgType(1);
                            msgNotify.setContent(content);
                            msgNotify.setCreateTime(new Date());
                            msgNotifyService.insertMsgNotify(msgNotify);
                        }
                    }
                }else if (Objects.nonNull(complainType) && complainType.equals(1)){
                    //有效举报群聊
                    Userinfo userinfoNew = new Userinfo();
                    userinfoNew.setUid(userComplainInfoDb.getReportedUid());
                    List<Userinfo> userinfos = userinfoService.selectUserinfoList(userinfoNew);
                    if (CollUtil.isNotEmpty(userinfos)) {
                        Userinfo userinfo1 = userinfos.get(0);
                        userinfo1.setUserStatus(0);
                        int i1 = userinfoService.updateUserinfo(userinfo1);
                        if (i1 > 0) {
                            //消息通知
                            String titleReported = USER_LOCK_MSG_NOTIFY_TITLE;
                            ;
                            String contentReported = USER_LOCK_MSG_NOTIFY_CONTENT;
                            contentReported = String.format(contentReported, detail);
                            //消息通知
                            MsgNotify msgNotifyReported = new MsgNotify();
                            msgNotifyReported.setUid(userComplainInfoDb.getReportedUid());
                            msgNotifyReported.setTitle(titleReported);
                            msgNotifyReported.setNotifyType(2);
                            msgNotifyReported.setMsgType(1);
                            msgNotifyReported.setContent(contentReported);
                            msgNotifyReported.setCreateTime(new Date());
                            msgNotifyService.insertMsgNotify(msgNotifyReported);

                            String title = USER_COMPLAIN_MSG_NOTIFY_TITLE;

                            String content = String.format(USER_COMPLAIN_MSG_NOTIFY_CONTENT, userinfo1.getNickname());
                            //消息通知
                            MsgNotify msgNotify = new MsgNotify();
                            msgNotify.setUid(userComplainInfoDb.getUid());
                            msgNotify.setTitle(title);
                            msgNotify.setNotifyType(2);
                            msgNotify.setMsgType(1);
                            msgNotify.setContent(content);
                            msgNotify.setCreateTime(new Date());
                            msgNotifyService.insertMsgNotify(msgNotify);
                        }
                    }
                } else if (Objects.nonNull(complainType) && complainType.equals(2)) {
                    Userinfo userinfoNew = new Userinfo();
                    userinfoNew.setUid(userComplainInfoDb.getReportedUid());
                    List<Userinfo> userinfos = userinfoService.selectUserinfoList(userinfoNew);
                    if (CollUtil.isNotEmpty(userinfos)) {
                        Userinfo userinfo1 = userinfos.get(0);
                        userinfo1.setUserStatus(0);
                        int i1 = userinfoService.updateUserinfo(userinfo1);
                        if (i1 > 0) {
                            //消息通知
                            String titleReported = USER_LOCK_MSG_NOTIFY_TITLE;
                            ;
                            String contentReported = USER_LOCK_MSG_NOTIFY_CONTENT;
                            contentReported = String.format(contentReported, detail);
                            //消息通知
                            MsgNotify msgNotifyReported = new MsgNotify();
                            msgNotifyReported.setUid(userComplainInfoDb.getReportedUid());
                            msgNotifyReported.setTitle(titleReported);
                            msgNotifyReported.setNotifyType(2);
                            msgNotifyReported.setMsgType(1);
                            msgNotifyReported.setContent(contentReported);
                            msgNotifyReported.setCreateTime(new Date());
                            msgNotifyService.insertMsgNotify(msgNotifyReported);

                            String title = USER_COMPLAIN_MSG_NOTIFY_TITLE;

                            String content = String.format(USER_COMPLAIN_MSG_NOTIFY_CONTENT, userinfo1.getNickname());
                            //消息通知
                            MsgNotify msgNotify = new MsgNotify();
                            msgNotify.setUid(userComplainInfoDb.getUid());
                            msgNotify.setTitle(title);
                            msgNotify.setNotifyType(2);
                            msgNotify.setMsgType(1);
                            msgNotify.setContent(content);
                            msgNotify.setCreateTime(new Date());
                            msgNotifyService.insertMsgNotify(msgNotify);
                        }
                    }

                } else if (Objects.nonNull(complainType) && complainType.equals(3)) {
                        //有效举报说说
                    Userinfo userinfoNew = new Userinfo();
                    userinfoNew.setUid(userComplainInfoDb.getReportedUid());
                    List<Userinfo> userinfos = userinfoService.selectUserinfoList(userinfoNew);
                    if (CollUtil.isNotEmpty(userinfos)) {
//                        被举报人信息
                        Userinfo userinfo1 = userinfos.get(0);
//                        userinfo1.setUserStatus(0);
//                        int i1 = userinfoService.updateUserinfo(userinfo1);
                        //消息通知
                        String titleReported = "账号功能暂停通知";

                        String contentReported = USER_LOCK_MSG_NOTIFY_CONTENT;
                        contentReported = String.format(contentReported, detail);
                        //消息通知
                        MsgNotify msgNotifyReported = new MsgNotify();
                        msgNotifyReported.setUid(userComplainInfoDb.getReportedUid());
                        msgNotifyReported.setTitle(titleReported);
                        msgNotifyReported.setNotifyType(2);
                        msgNotifyReported.setMsgType(1);
                        msgNotifyReported.setContent(contentReported);
                        msgNotifyReported.setCreateTime(new Date());
                        msgNotifyService.insertMsgNotify(msgNotifyReported);

                        String title = USER_COMPLAIN_MSG_NOTIFY_TITLE;

                        String content = String.format(USER_COMPLAIN_MSG_NOTIFY_CONTENT, userinfo1.getNickname());
                        //消息通知
                        MsgNotify msgNotify = new MsgNotify();
                        msgNotify.setUid(userComplainInfoDb.getUid());
                        msgNotify.setTitle(title);
                        msgNotify.setNotifyType(2);
                        msgNotify.setMsgType(1);
                        msgNotify.setContent(content);
                        msgNotify.setCreateTime(new Date());
                        msgNotifyService.insertMsgNotify(msgNotify);
                    }

                }


            }
        }
        return toAjax(i);
    }

    /**
     * 获取用户举报他人信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:userComplainInfo:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(userComplainInfoService.selectUserComplainInfoById(id));
    }

}
