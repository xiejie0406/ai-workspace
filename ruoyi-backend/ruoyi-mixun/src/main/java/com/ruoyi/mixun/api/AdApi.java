package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.integration.MixunEnabled;
import org.springframework.web.bind.annotation.*;

/** 旧客户端兼容入口：广告已按用户决定移除，不接收或处理广告业务数据。 */
@MixunEnabled
@RestController("com.ruoyi.mixun.api.AdApi")
@RequestMapping("/mixun/api/ad")
public class AdApi {
    @PostMapping("/adList")
    public Result<Void> adList() {
        return Result.failure("广告功能已移除");
    }

    @PostMapping("/adFeedback")
    public Result<Void> adFeedback() {
        return Result.failure("广告功能已移除");
    }

    @PostMapping("/adClick")
    public Result<Void> adClick() {
        return Result.failure("广告功能已移除");
    }

    @PostMapping("/adConnect")
    public Result<Void> adConnect() {
        return Result.failure("广告功能已移除");
    }

}
