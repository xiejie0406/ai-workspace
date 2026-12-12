package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IMsgNotifyService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.MsgNotify;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 消息通知Controller
 *
 * @author ruoyi
 * @date 2023-03-24
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.MsgNotifyController")
@RequestMapping("/mixun/admin/msgNotify")
public class MsgNotifyController extends BaseController {
    @Autowired
    private IMsgNotifyService msgNotifyService;

    /**
     * 查询消息通知列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:msgNotify:list')")
    @GetMapping("/list")
    public TableDataInfo list(MsgNotify msgNotify) {
        startPage();
        List<MsgNotify> list = msgNotifyService.selectMsgNotifyList(msgNotify);
        return getDataTable(list);
    }

    /**
     * 导出消息通知列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:msgNotify:export')")
    @Log(title = "消息通知", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, MsgNotify msgNotify) {
        List<MsgNotify> list = msgNotifyService.selectMsgNotifyList(msgNotify);
        ExcelUtil<MsgNotify> util = new ExcelUtil<MsgNotify>(MsgNotify.class);
        util.exportExcel(response, list, "消息通知数据");
    }

    /**
     * 获取消息通知详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:msgNotify:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(msgNotifyService.selectMsgNotifyById(id));
    }

    /**
     * 新增消息通知
     */
    @PreAuthorize("@ss.hasPermi('mixun:msgNotify:add')")
    @Log(title = "消息通知", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody MsgNotify msgNotify) {
        return toAjax(msgNotifyService.insertMsgNotify(msgNotify));
    }

    /**
     * 修改消息通知
     */
    @PreAuthorize("@ss.hasPermi('mixun:msgNotify:edit')")
    @Log(title = "消息通知", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody MsgNotify msgNotify) {
        return toAjax(msgNotifyService.updateMsgNotify(msgNotify));
    }

    /**
     * 删除消息通知
     */
    @PreAuthorize("@ss.hasPermi('mixun:msgNotify:remove')")
    @Log(title = "消息通知", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(msgNotifyService.deleteMsgNotifyByIds(ids));
    }
}
