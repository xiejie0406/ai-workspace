package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.dto.business.EnrollListReply;
import com.ruoyi.mixun.dto.business.EnrollReply;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.ITaskService;
import com.ruoyi.mixun.vo.business.EnrollRequest;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * @Author:
 * @Description: com.ruoyi.mixun.shortmovieapi.api.task
 * @Date: 2022/8/20 14:45
 */
@Api(tags = "任务Api")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.TaskApi")
@RequestMapping("/mixun/api/task")
@Slf4j
public class TaskApi extends BaseApi {

    @Autowired
    ITaskService taskService;
    @Autowired
    private UserTokenOperator userTokenOperator;


//    @ApiOperation("每日签到列表")
    @ApiOperation("每日签到奖励查询")
    @PostMapping("/enroll/list")
    public Result<EnrollListReply> getEnrollList(@RequestHeader Map<String, String> headers,
                                                 @RequestBody EnrollRequest req) {
        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);
//        根据Uid、公众号appId查询签到
        return Result.success(taskService.getEnrollList(uid, req.getMpAppid()));
    }


    @ApiOperation("签到")
    @PostMapping("/enroll")
    public Result<EnrollReply> enroll(@RequestHeader Map<String, String> headers) {
        String token = getToken(headers);
        Long uid = userTokenOperator.getUidByToken(token);

        EnrollReply enrollReply = taskService.enroll(uid);
        return Result.success(enrollReply);
    }

//    @ApiOperation("签到V2")
//    @PostMapping("/enrollV2")
//    public Result<EnrollReply> enrollV2(@RequestHeader Map<String, String> headers) {
//        String token = getToken(headers);
//        Long uid = userTokenOperator.getUidByToken(token);
//
//        EnrollReply enrollReply = taskService.enrollV2(uid);
//        return Result.success(enrollReply);
//    }


}
