/*
 *
 *  * Copyright (C),  若依
 *  * Author:   zhangruiqun@yuliao520.cn
 *  * Description:
 *  * History:
 *  * <author>      <time>      <version>    <desc>
 *  * 修改人姓名    修改时间    版本号       描述
 *
 */

package com.ruoyi.mixun.common.utils.oss.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * oss 配置
 *
 * @author zhangruiqun@yuliao520.cn
 */
@Lazy
@Setter
@Getter
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.common.utils.oss.properties.OssProperties")
@ConfigurationProperties(prefix = "oss")
//@RefreshScope
public class OssProperties {
    private String endpoint;
    private String accessKey;
    private String accessSecret;

    /**
     * 指定软链接名称
     */
    private String linkDir;
    /**
     * 文件存储目录
     */
    private String fileDir;

    private String imgBucketName;
    private String imgDomain;


    /**
     * 下载到本地的目录
     */
    private String downloadDir;
}
