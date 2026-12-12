package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;

import com.ruoyi.mixun.admin.service.business.IChatCircleService;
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
import com.ruoyi.mixun.model.ChatCircle;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 聊天圈子Controller
 * 
 * @author ruoyi
 * @date 2023-09-12
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.ChatCircleController")
@RequestMapping("/mixun/admin/chatCircle")
public class ChatCircleController extends BaseController
{
    @Autowired
    private IChatCircleService chatCircleService;

    /**
     * 查询聊天圈子列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatCircle:list')")
    @GetMapping("/list")
    public TableDataInfo list(ChatCircle chatCircle)
    {
        startPage();
        List<ChatCircle> list = chatCircleService.selectChatCircleList(chatCircle);
        return getDataTable(list);
    }

    /**
     * 导出聊天圈子列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatCircle:export')")
    @Log(title = "聊天圈子", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, ChatCircle chatCircle)
    {
        List<ChatCircle> list = chatCircleService.selectChatCircleList(chatCircle);
        ExcelUtil<ChatCircle> util = new ExcelUtil<ChatCircle>(ChatCircle.class);
        util.exportExcel(response, list, "聊天圈子数据");
    }

    /**
     * 获取聊天圈子详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatCircle:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(chatCircleService.selectChatCircleById(id));
    }

    /**
     * 新增聊天圈子
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatCircle:add')")
    @Log(title = "聊天圈子", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ChatCircle chatCircle)
    {
        return toAjax(chatCircleService.insertChatCircle(chatCircle));
    }

    /**
     * 修改聊天圈子
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatCircle:edit')")
    @Log(title = "聊天圈子", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody ChatCircle chatCircle)
    {
        return toAjax(chatCircleService.updateChatCircle(chatCircle));
    }

    /**
     * 删除聊天圈子
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatCircle:remove')")
    @Log(title = "聊天圈子", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(chatCircleService.deleteChatCircleByIds(ids));
    }
}
