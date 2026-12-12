package com.ruoyi.mixun.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.model.RedPackGet;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.business.RedPackGetReply;
import com.ruoyi.mixun.exception.WxUserApiException;
import com.ruoyi.mixun.service.business.IRedPackGetService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.business.IUserinfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Slf4j
@Api(tags = "红包相关")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.RedPackApi")
@RequestMapping("/mixun/api/redPack")
public class RedPackApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IRedPackGetService redPackGetService;
    @Autowired
    private RedissonClient redissonClient;


    @ApiOperation("红包领取")
    @PostMapping("/redPackGet")
    public Result<RedPackGetReply> redPackGet(@RequestHeader Map<String, String> headers) throws Exception {
        Long uid = userService.getUidByToken(getToken(headers));

        Userinfo userinfo = userinfoService.selectByUid(uid);
        if (userinfo.getMemberLevel() <= 0) {
            return Result.failure("仅限有效充值会员领取");
        }

        String redPackUrl;

        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.USER_RED_PACK_GET_LOCK_PREFIX + uid);

        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("用户领取异常:重复领取 -> uid:{}", uid);
                throw new WxUserApiException("请勿重复领取");
            }

            LocalDateTime plus = LocalDateTime.now().plus(-95, ChronoUnit.DAYS);
            LambdaQueryWrapper<RedPackGet> queryWrapper = Wrappers.lambdaQuery();
            queryWrapper.eq(RedPackGet::getUid, uid);
            queryWrapper.gt(RedPackGet::getGetTime, plus);
            List<RedPackGet> list = redPackGetService.list(queryWrapper);
            if (CollUtil.isNotEmpty(list)) {
                return Result.failure("您已领取过，再次领取需要满三个月");
            }
            LambdaQueryWrapper<RedPackGet> queryWrapper2 = Wrappers.lambdaQuery();
            queryWrapper2.eq(RedPackGet::getStatus, 0);
            List<RedPackGet> list1 = redPackGetService.list(queryWrapper2);
            if (CollUtil.isEmpty(list1)) {
                return Result.failure("获取不到红包，请联系平台配置");
            }
            Random random = new Random();
            RedPackGet redPackGet = list1.get(random.nextInt(list1.size()));

            Long id = redPackGet.getId();
            redPackUrl = redPackGet.getRedPackUrl();
            LambdaUpdateWrapper<RedPackGet> updateWrapper = Wrappers.lambdaUpdate();
            updateWrapper.eq(RedPackGet::getId, id);
            updateWrapper.set(RedPackGet::getUid, uid);
            updateWrapper.set(RedPackGet::getStatus, 1);
            updateWrapper.set(RedPackGet::getGetTime, new Date());
            boolean update = redPackGetService.update(updateWrapper);
            if (!update) {
                return Result.failure("获取红包失败，请联系平台配置");
            }
        } catch (Exception e) {
            log.error("调用领取红包API出现异常", e);
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }

        RedPackGetReply redPackGetReply = new RedPackGetReply();
        redPackGetReply.setRedPackUrl(redPackUrl);
        return Result.success(redPackGetReply);
    }


}
