package com.ruoyi.mixun.api;

import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.util.jiguangpushdemo.JiGuangPushService;
import com.ruoyi.mixun.util.jiguangpushdemo.PushBean;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Api(tags = "极光推送测试")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.MyJpushApiTest")
@RequestMapping("/mixun/api/myJpush")
public class MyJpushApiTest {

    @Autowired
    private JiGuangPushService jiGuangService; //注入极光推送服务类对象

    @ApiOperation("极光推送测试-指定id")
    @PostMapping("/myJPushClientTestAll")
    public Result<Void> myJPushClientTestAll(@RequestHeader Map<String, String> headers) {

        //定义和赋值推送实体
        PushBean pushBean = new PushBean();
        pushBean.setTitle("极光测试..");
        pushBean.setAlert("密询");

        //额外推送信息
        Map<String,String> map = new HashMap<>();
        map.put("xxx","xxx");
        pushBean.setExtras(map);
        //进行推送，推送到所有使用Android客户端的用户，返回推送结果布尔值
        boolean flag = jiGuangService.pushAndroid(pushBean);
        log.info("推送结果：{}",flag);
        return Result.success();
    }

    @ApiOperation("极光推送测试-指定id")
    @PostMapping("/myJPushClientTestOne")
    public Result<Void> myJPushClientTestOne(@RequestHeader Map<String, String> headers) {

        //定义和赋值推送实体
        PushBean pushBean = new PushBean();
        pushBean.setTitle("标题");
        pushBean.setAlert("测试消息");
        //额外推送信息
        Map<String,String> map = new HashMap<>();
        map.put("userName","张三");
        pushBean.setExtras(map);
        //进行推送，推送到指定Android客户端的用户，返回推送结果布尔值
        String [] rids = new String[1];
        rids[0]  = "100d855908414005d90";//指定id
        boolean flag = jiGuangService.pushAndroid(pushBean,rids);
        return Result.success();
    }
}
