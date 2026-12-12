package com.ruoyi.mixun.api;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Maps;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.AppStartLog;
import com.ruoyi.mixun.dto.AppUpdateInfoDTO;
import com.ruoyi.mixun.dto.AppUpdateParam;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.AppService;
import com.ruoyi.mixun.service.business.IAppStartLogService;
import com.ruoyi.mixun.service.business.IEventTrackLogService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.vo.ListAppDictionaryItemsParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.ruoyi.mixun.util.TokenUtil.HTTP_HEADER_TOKEN_KEY;


@Api(tags = "APP升级")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.AppApi")
@RequestMapping("/mixun/api/app")
@Slf4j
public class AppApi extends BaseApi {

    @Autowired
    private AppService appService;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;
    @Autowired
    private IUserService userService;
    @Autowired
    private UserTokenOperator userTokenOperator;
    @Autowired
    private IEventTrackLogService eventTrackLogService;
    @Autowired
    private IAppStartLogService appStartLogService;


    @ApiOperation("升级检测")
    @PostMapping("/update")
    public Result<AppUpdateInfoDTO> checkUpdate(@RequestHeader Map<String, String> headers,
                                                @RequestBody AppUpdateParam param) {
        Long myUid = null;
        String token = headers.get(HTTP_HEADER_TOKEN_KEY.toLowerCase());
        if (StringUtils.isNotBlank(token)) {
            myUid = userTokenOperator.getUidByToken(token);
        }
        Validate.notNull(param.getVersionCode(), "当前版本号不能为空");
        CommonParam commonParam = getCommonParam(headers);

        AppUpdateInfoDTO appUpdateInfoDTO = appService.checkUpdateNew(param.getVersionCode(), commonParam, myUid);
        if (appUpdateInfoDTO == null) {
            return Result.failure("获取版本更新信息失败");
        }
        log.info("checkUpdate >> device:{}, ch:{}, verCode:{}, verName:{}, updateVerCode:{}, updateVerName:{}",
                commonParam.getDeviceId(), commonParam.getCh(), param.getVersionCode(), commonParam.getVer(),
                appUpdateInfoDTO.getVersionCode(), appUpdateInfoDTO.getVersionName());
        return Result.success(appUpdateInfoDTO);
    }


    @ApiOperation("获取App配置&字典配置")
    @PostMapping("/config")
    public Result<Map<String, Object>> listAppDictionaryItems(@RequestHeader Map<String, String> headers,
                                                              @RequestBody ListAppDictionaryItemsParam param) {
        CommonParam commonParam = getCommonParam(headers);
        log.info("获取App配置 ==> param: {}, commonParam: {}", param, commonParam);

        Map<String, Object> result = Maps.newHashMap();
        // app字典配置项
        Map<String, String> data;
        if (StringUtils.isBlank(param.getGroup())) {
            data = appService.listAppDictionaryItems();
        } else {
            data = appService.listAppDictionaryItemsByGroup(param.getGroup());
        }
        if (data == null) {
            return Result.failure("获取配置信息失败");
        }
        data.forEach(result::putIfAbsent);
        try {
            Long uid = -1L;
            eventTrackLogService.insert(uid, "app_start", EventTypeEnum.app_start, commonParam);
            AppStartLog appStartLog = new AppStartLog();
            appStartLog.setMac(commonParam.getMac());
            List<AppStartLog> list = appStartLogService.getList(appStartLog);
            if(CollUtil.isEmpty(list)){
                channelKafkaSendFacadeService.sendKafkaChannelStartApp(uid, commonParam);
            }
            appStartLogService.insert(uid, commonParam);

        } catch (Exception e) {
            log.error("获取App配置获取用户信息失败" + e.getMessage());
        }

        return Result.success(result);
    }


//    @ApiOperation("获取oss签名")
//    @ApiResponses({
//            @ApiResponse(code = 200, message = "oss签名串")
//    })
//    @PostMapping("/oss/sign")
//    public String getOssSignature(@RequestBody String content) {
//        return appService.getOssSignature(content);
//    }


//    @ApiOperation("获取oss签名（加密）")
//    @ApiResponses({
//            @ApiResponse(code = 200, message = "oss签名串（加密）")
//    })


//    @PostMapping("/oss/sign/enc")
//    public String getEncodedOssSignature(@RequestBody String content) {
//        String decContent = crypto.decrypt(content);
//        return crypto.encrypt(appService.getOssSignature(decContent));
//    }


//    @PostMapping("/job/invite-reward/do")
//    public Result<Void> doInviteRewardJob(@RequestBody SecretParam param) {
//        inviteRewardStatJob.doJob();
//        return Result.success();
//    }

//    @PostMapping("/job/reset-honour-cache")
//    public Result<Void> resetHonourCache(@RequestBody SecretParam param) {
//        if("day".equalsIgnoreCase(param.getSecret())) {
////            userHonourTaskService.resetAnchorDailyHonourTaskData();
//        } else if("week".equalsIgnoreCase(param.getSecret())) {
//            userHonourTaskService.resetAnchorWeeklyHonourTaskData();
//        }
//        return Result.success();
//    }


}
