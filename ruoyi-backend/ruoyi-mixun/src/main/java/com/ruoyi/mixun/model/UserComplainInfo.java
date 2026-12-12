package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户举报他人信息
 */
@Data
@NoArgsConstructor
@ToString
@TableName(value = "w_user_complain_info", autoResultMap = true)
public class UserComplainInfo extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -8692857787777369587L;

    @TableId(type = IdType.AUTO)
    private Long id;
    @Excel(name = "uid")
    private Long uid;
    @Excel(name = "被举报的用户uid")
    private Long reportedUid;

    private String reasonIds;
    @Excel(name = "举报原因")
    private String detail;
    @Excel(name = "详情")
    private String reason;

    @ApiModelProperty("被举报人群聊id")
    private Long groupId;
    @ApiModelProperty("被举报人圈子id")
    private Long circleId;
    @ApiModelProperty("被举报人说说id")
    private Long talkId;

    @ApiModelProperty("相关图片url地址")
    private String img;
    @ApiModelProperty("相关聊天记录")
    private String chatMsg;

    @Excel(name = "状态，1：有效举报，2：无效举报，0：未处理")
    private Integer status;
    @Excel(name = "处罚结果")
    private Integer punish;

    private String remark;
    private String auditResult;
    private Integer adminUid;
    @ApiModelProperty("举报类型")
    private Integer complainType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
    @Excel(name = "奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励")
    private Integer rewardStatus;
    @Excel(name = "审核名称")
    private String verifyName;
    private Long relatedId;
}
