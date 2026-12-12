package com.ruoyi.mixun.api;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.model.Follow;
import com.ruoyi.mixun.model.UserPrivacySettings;
import com.ruoyi.mixun.service.business.IFollowService;
import com.ruoyi.mixun.service.business.IUserPrivacySettingsService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.UserContactBookParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@Slf4j
@Api(tags = "用户隐私设置")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.UserPrivacySettingsApi")
@RequestMapping("/mixun/api/userPrivacySettings")
public class UserPrivacySettingsApi extends BaseApi {

    @Autowired
    private IUserPrivacySettingsService userPrivacySettingsService;
    @Autowired
    private IUserService userService;
    @Autowired
    private IFollowService followService;

    // 新增或者更新
    @ApiOperation("用户隐私设置")
    @PostMapping("/add")
    public Result<Void> add(@RequestHeader Map<String, String> headers, @RequestBody UserPrivacySettings userPrivacySettings) {
        log.info("UserPrivacySettingsApi.add UserPrivacySettings={}", userPrivacySettings);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", uidBy);
        UserPrivacySettings userPrivacySettingsDb = userPrivacySettingsService.getOne(settingsQueryWrapper);
        userPrivacySettings.setUid(uidBy);

        if (Objects.nonNull(userPrivacySettingsDb)) {
            userPrivacySettings.setId(userPrivacySettingsDb.getId());
            userPrivacySettingsService.updateById(userPrivacySettings);
        } else {
            userPrivacySettingsService.save(userPrivacySettings);
        }
        return Result.success();
    }

//    @ApiOperation("推荐、附近、关注标记")
//    @PostMapping("/MarkForRecommendations")
//    public Result<Void> MarkForRecommendations(@RequestHeader Map<String, String> headers, @RequestBody MarkRecommendationsParam param) {
//
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", uidBy);
//        UserPrivacySettings userPrivacySettings = userPrivacySettingsService.getOne(settingsQueryWrapper);
//        if (Objects.nonNull(userPrivacySettings)) {
//            userPrivacySettings.setPageMarkup(param.getPageMarkup());
//            boolean b = userPrivacySettingsService.updateById(userPrivacySettings);
//        } else {
//            UserPrivacySettings userPrivacySettingsDb = new UserPrivacySettings();
//            userPrivacySettings.setUid(uidBy);
//            userPrivacySettings.setPageMarkup(param.getPageMarkup());
//            boolean b = userPrivacySettingsService.save(userPrivacySettings);
//        }
//        return Result.success();
//    }


    @ApiOperation("用户隐私列表查询")
    @PostMapping("/list")
    public Result<UserPrivacySettings> list(@RequestHeader Map<String, String> headers, @RequestBody UserContactBookParam param) {
        log.info("UserPrivacySettingsApi.list param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long uid = param.getId();
        if (Objects.nonNull(uid)) {
            QueryWrapper<UserPrivacySettings> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", uid);
            UserPrivacySettings one = userPrivacySettingsService.getOne(wrapper);
            return Result.success(one);
        } else {
            QueryWrapper<UserPrivacySettings> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", uidBy);
            UserPrivacySettings one = userPrivacySettingsService.getOne(wrapper);
            return Result.success(one);
        }
    }


    @ApiOperation("查询是否可以私聊")
    @PostMapping("/checkPrivately")
    public Result<Boolean> checkPrivately(@RequestHeader Map<String, String> headers, @RequestBody UserContactBookParam param) {
        log.info("UserPrivacySettingsApi.checkPrivately param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long uid = param.getId();

        QueryWrapper<UserPrivacySettings> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid);
        UserPrivacySettings one = userPrivacySettingsService.getOne(wrapper);

        Integer privateFan = one.getPrivateFan();
        if (privateFan == 1){
            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("user_id", uid).eq("follow_user_id",uidBy);
            Follow follow = followService.getOne(followWrapper);
            if (Objects.nonNull(follow)){
                return Result.success(true);
            }else {
                return Result.success(false);
            }
        }
        Integer privateFollow = one.getPrivateFollow();
        if (privateFollow == 1){
            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("user_id", uidBy).eq("follow_user_id",uid);
            Follow follow = followService.getOne(followWrapper);
            if (Objects.nonNull(follow)){
                return Result.success(true);
            }else {
                return Result.success(false);
            }
        }
        Integer privateIncognizant = one.getPrivateIncognizant();
        if (privateIncognizant == 1){

        }
        return Result.success(true);
    }


}

