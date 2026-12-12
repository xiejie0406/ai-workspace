package com.ruoyi.mixun.web.controller.business;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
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
import com.ruoyi.mixun.model.ChatUserList;
import com.ruoyi.mixun.admin.service.business.IChatUserListService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 聊天用户列表Controller
 *
 * @author ruoyi
 * @date 2023-09-10
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.ChatUserListController")
@RequestMapping("/mixun/admin/chatUserList")
public class ChatUserListController extends BaseController
{
    @Autowired
    private IChatUserListService chatUserListService;

    /**
     * 查询聊天用户列表列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatUserList:list')")
    @GetMapping("/list")
    public TableDataInfo list(ChatUserList chatUserList)
    {
//        1、开启分页
        startPage();
//        2、查询列表数据
        List<ChatUserList> list = chatUserListService.selectChatUserListList(chatUserList);
        return getDataTable(list);
    }

    /**
     * 导出聊天用户列表列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatUserList:export')")
    @Log(title = "聊天用户列表", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, ChatUserList chatUserList)
    {
        List<ChatUserList> list = chatUserListService.selectChatUserListList(chatUserList);
        ExcelUtil<ChatUserList> util = new ExcelUtil<ChatUserList>(ChatUserList.class);
        util.exportExcel(response, list, "聊天用户列表数据");
    }

    /**
     * 获取聊天用户列表详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatUserList:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(chatUserListService.selectChatUserListById(id));
    }

    /**
     * 新增聊天用户列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatUserList:add')")
    @Log(title = "聊天用户列表", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ChatUserList chatUserList)
    {
        return toAjax(chatUserListService.insertChatUserList(chatUserList));
    }

    /**
     * 修改聊天用户列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatUserList:edit')")
    @Log(title = "聊天用户列表", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody ChatUserList chatUserList)
    {
        return toAjax(chatUserListService.updateChatUserList(chatUserList));
    }

    /**
     * 删除聊天用户列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:chatUserList:remove')")
    @Log(title = "聊天用户列表", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(chatUserListService.deleteChatUserListByIds(ids));
    }
}
