package com.ruoyi.mixun.api;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.model.ChatGroupNotice;
import com.ruoyi.mixun.service.business.IChatGroupNoticeService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.ChatGroupNoticeParam;
import com.ruoyi.mixun.vo.business.GroupNoticeAddParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@Slf4j
@Api(tags = "群公告控制器")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.ChatGroupNoticeApi")
@RequestMapping("/mixun/api/ChatGroupNotice")
public class ChatGroupNoticeApi extends BaseApi {

    @Autowired
    private IUserService userService;

    @Autowired
    private IChatGroupNoticeService chatGroupNoticeService;

    @ApiOperation("群公告添加")
    @PostMapping("/add")
    public Result<Void> add(@RequestHeader Map<String, String> headers,
                            @RequestBody GroupNoticeAddParam param) {
        log.info("ChatGroupNoticeApi.add param={}", param);
        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));
        ChatGroupNotice chatGroupNotice = new ChatGroupNotice();
        BeanUtil.copyProperties(param, chatGroupNotice);
        chatGroupNotice.setCreateBy(uidBy);
        chatGroupNotice.setCreateTime(new Date());
        chatGroupNotice.setStatus(0);

        boolean isOk = chatGroupNoticeService.JudgmentGroupAuthority(uidBy, chatGroupNotice.getGroupId());
        if (!isOk) {
            return Result.failure("只有群主或者管理员才有权限添加群公告");
        }
        boolean b = chatGroupNoticeService.save(chatGroupNotice);
        if (b) {
            return Result.success();
        } else {
            return Result.failure("添加失败");
        }
    }


    @ApiOperation("群公告修改")
    @PostMapping("/update")
    public Result<Void> update(
            @RequestHeader Map<String, String> headers,@RequestBody GroupNoticeAddParam param) {
        log.info("ChatGroupNoticeApi.update param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatGroupNotice chatGroupNotice = new ChatGroupNotice();
        BeanUtil.copyProperties(param, chatGroupNotice);

        // 设置修改人和修改时间
        chatGroupNotice.setUpdateBy(uidBy);
        chatGroupNotice.setUpdateTime(new Date()); // 使用当前时间作为修改时间
        boolean b = chatGroupNoticeService.updateById(chatGroupNotice);
        if (b) {
            return Result.success();
        } else {
            return Result.failure("修改失败");
        }
    }

    @ApiOperation("群公告根据id 去查询一条数据")
    @PostMapping("/getById")
    public Result<ChatGroupNotice> getById(
            @RequestHeader Map<String, String> headers,
            @RequestBody @Valid ChatGroupNoticeParam param) {
        log.info("ChatGroupNoticeApi.getById param={}", param);
        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatGroupNotice chatGroupNotice = chatGroupNoticeService.getById(param.getId());
        return Result.success(chatGroupNotice);
    }


    @ApiOperation("群公告根据id 去删除一条数据")
    @PostMapping("/removeById")
    public Result<Void> removeById(@RequestHeader Map<String, String> headers,
                                   @RequestBody @Valid ChatGroupNoticeParam param) {
        log.info("ChatGroupNoticeApi.removeById param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));
        boolean isOk = chatGroupNoticeService.JudgmentGroupAuthority(uidBy, param.getGroupId());
        if (!isOk) {
            return Result.failure("只有群主或者管理员才有权限添加群公告");
        }

        boolean b = chatGroupNoticeService.removeById(param.getId());
        if (b) {
            return Result.success();
        } else {
            return Result.failure("删除失败");
        }
    }

    /**
     * 查询群公告列表
     */
    @ApiOperation("群公告列表查询")
    @PostMapping("/list")
    public Result<List<ChatGroupNotice>> list(@RequestHeader Map<String, String> headers,
                                              @RequestBody @Valid GroupNoticeAddParam param) {
        log.info("ChatGroupNoticeApi.list param={}", param);
        QueryWrapper<ChatGroupNotice> wrapper = new QueryWrapper<>();
        wrapper.eq("group_id", param.getGroupId());
        List<ChatGroupNotice> list = chatGroupNoticeService.list(wrapper);
        return Result.success(list);
    }

}

