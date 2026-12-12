package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 小程序信息
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("w_mini_app_info")
@ApiModel(value="MiniAppInfo对象", description="小程序信息")
public class MiniAppInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "小程序名称")
    private String appName;

    @ApiModelProperty(value = "小程序appid")
    private String appId;

    @ApiModelProperty(value = "小程序密钥")
    private String appSecret;

    /**
     * 极光key
     */
    @Excel(name = "极光key")
    private String jiguangKey;
    /**
     * 极光secret
     */
    @Excel(name = "极光secret")
    private String jiguangSecret;

    @ApiModelProperty(value = "微信支付配置id")
    private Long payConfigId;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createAt;

    @ApiModelProperty(value = "默认公众号url")
    private String defaultUrl;

    @ApiModelProperty(value = "小程序类型")
    private Integer platType;

    @ApiModelProperty(value = "ios支付开关")
    private Boolean iosPayEnable;

    @ApiModelProperty(value = "企业微信二维码链接")
    private String qyQrUrl;

    @ApiModelProperty(value = "小程序数据类型1-短剧类 2-非短剧类")
    private Integer appDataType;
}
