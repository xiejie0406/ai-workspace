package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.service.business.IEventTrackLogService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.EventTrackParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Map;


@Api(tags = "事件埋点api")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.EventTrackApi")
@RequestMapping("/mixun/api/eventTrack")
@Slf4j
public class EventTrackApi extends BaseApi {
    @Autowired
    private IUserService userService;
    @Autowired
    private IEventTrackLogService eventTrackLogService;

    @ApiOperation("埋点上报")
    @PostMapping("/save")
    public Result<Void> save(@RequestHeader Map<String, String> headers,
                             @Valid @RequestBody EventTrackParam param) {
        Long uid = userService.getUidByToken(getToken(headers));
        CommonParam commonParam = getCommonParam(headers);

        eventTrackLogService.insert(uid, param.getPageFrom(), param.getEventType(), commonParam);
        return Result.success();
    }
}
