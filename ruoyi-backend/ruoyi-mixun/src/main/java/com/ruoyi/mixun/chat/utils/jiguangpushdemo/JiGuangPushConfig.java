package com.ruoyi.mixun.chat.utils.jiguangpushdemo;

import cn.jpush.api.JPushClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**极光推送配置
 *
 * @email: pengyujun53@163.com
 * @author: peng_YuJun
 * @date: 2022/12/27
 * @time: 9:02
 */
@com.ruoyi.mixun.integration.MixunEnabled
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="mixun.integrations", name="jpush-enabled", havingValue="true")
@Configuration("com.ruoyi.mixun.chat.utils.jiguangpushdemo.JiGuangPushConfig")
public class JiGuangPushConfig {
    /**
     * 极光官网-个人管理中心-appkey
     * https://www.jiguang.cn/
     */
    @Value("${jpush.appkey}")
    private String appkey;

    /**
     * 极光官网-个人管理中心-点击查看-secret
     */
    @Value("${jpush.secret}")
    private String secret;


    private JPushClient jPushClient;

    /**
     * 推送客户端
     * @return
     */
    @PostConstruct
    public void initJPushClient() {
        jPushClient = new JPushClient(secret, appkey);
    }

    /**
     * 获取推送客户端
     * @return
     */
    public JPushClient getJPushClient() {
        return jPushClient;
    }
}
