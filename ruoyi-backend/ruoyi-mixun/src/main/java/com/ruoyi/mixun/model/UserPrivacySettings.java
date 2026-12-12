package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

/**
 * 用户隐私设置
 *
 * @author ruoyi
 * @date 2024-05-21
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@ToString
@TableName("w_user_privacy_settings")
public class UserPrivacySettings {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid */
    @ApiModelProperty(value = "用户id")
    private Long uid;

    @Excel(name = "关闭主页 1关闭 0开启")
    @ApiModelProperty(value = "关闭主页 1关闭 0开启")
    private Integer closeHome;

    @Excel(name = "关闭点赞 1关闭 0开启")
    @ApiModelProperty(value = "关闭点赞 1关闭 0开启")
    private Integer turnOffLikes;

    /** 文件地址 */
    @Excel(name = "隐藏粉丝列表 1隐藏 0不隐藏")
    @ApiModelProperty(value = "隐藏粉丝列表 1隐藏 0不隐藏")
    private Integer hideFans;
    @ApiModelProperty(value = "隐藏关注列表 1隐藏 0不隐藏")
    private Integer hideFollow;
    @ApiModelProperty(value = "关注可私聊 1开启 0关闭")
    private Integer privateFollow;
    @ApiModelProperty(value = "粉丝可私聊 1开启 0关闭")
    private Integer privateFan;
    @ApiModelProperty(value = "排除关注粉丝可私聊  1开启 0关闭")
    private Integer privateIncognizant;
    @ApiModelProperty(value = "1 关闭昵称发现，0不关闭")
    private Integer nicknameFind;
    @ApiModelProperty(value = "1 关闭密询号发现，0不关闭")
    private Integer mixunIdFind;
    @ApiModelProperty(value = "1 关闭手机发现，0不关闭")
    private Integer phoneFind;

//    @ApiModelProperty(value = "1推荐、2附近、3关注 -")
    private Integer pageMarkup;
//    @ApiModelProperty(value = "打赏功能 1关闭")
    private Integer rewardStatus;
    @ApiModelProperty(value = "个性化推荐 0关闭 1打开")
    private Integer individuation;


}
