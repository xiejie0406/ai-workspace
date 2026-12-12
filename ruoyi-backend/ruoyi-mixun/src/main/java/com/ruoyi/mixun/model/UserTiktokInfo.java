package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;


/**
*
* 抖音授权登录数据
*
* @author
* @since 2022-08-17
*/
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_user_tiktok_info")
@ApiModel(value="UserTiktokInfo对象", description="抖音授权登录数据")
public class UserTiktokInfo implements Serializable {

private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "user表的id")
    private Long uid;

    @ApiModelProperty(value = "抖音open_ID")
    private String openId;

    @ApiModelProperty(value = "抖音union_ID")
    private String unionId;

    @ApiModelProperty(value = "抖音昵称")
    private String nickname;

    @ApiModelProperty(value = "性别")
    private String sex;

    @ApiModelProperty(value = "抖音头像url")
    private String headImgUrl;

    private String maAppid;


}
