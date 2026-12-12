package com.ruoyi.mixun.api;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.model.Emote;
import com.ruoyi.mixun.service.business.IEmoteService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.EmoteAddParam;
import com.ruoyi.mixun.vo.business.EmoteParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
@Api(tags = "表情包控制器")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.EmoteApi")
@RequestMapping("/mixun/api/emote")
public class EmoteApi extends BaseApi {

    @Autowired
    private IEmoteService emoteService;
    @Autowired
    private IUserService userService;

    // 新增或者更新
    @ApiOperation("表情包添加")
    @PostMapping("/add")
    public Result<Void> add(@RequestHeader Map<String, String> headers, @RequestBody EmoteAddParam param) {
        log.info("EmoteApi.add param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Emote emote = new Emote();
        BeanUtil.copyProperties(param, emote);
        emote.setUid(uidBy);
        emote.setType("1");
        emote.setTime(new Date());
        emote.setEnable(1);
        boolean b =  emoteService.save(emote);
        if (b) {
            return Result.success();
        } else {
            return Result.failure("添加失败");
        }
    }

    @ApiOperation("表情包根据id 去删除一条数据")
    @PostMapping("/removeById")
    public Result<Void> removeById(@RequestHeader Map<String, String> headers,@RequestBody EmoteParam param) {
        log.info("EmoteApi.removeById param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        boolean b =  emoteService.removeById(param.getId());
        if (b) {
            return Result.success();
        } else {
            return Result.failure("删除失败");
        }
    }

    /**
     * 查询表情包列表
     */
    @ApiOperation("表情包列表查询")
    @PostMapping("/list")
    public Result<List<Emote>> list(@RequestHeader Map<String, String> headers)
    {
        log.info("EmoteApi.list ");
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<Emote> wrapper = new QueryWrapper<>();
        wrapper.eq("uid",uidBy);
        List<Emote> list = emoteService.list(wrapper);
        return Result.success(list);
    }

}

