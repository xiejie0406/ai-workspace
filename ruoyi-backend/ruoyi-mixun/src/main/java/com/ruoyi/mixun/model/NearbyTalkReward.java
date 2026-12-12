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
import java.time.LocalDateTime;


/**
*
* 用户打赏流水
*
* @author sueyoung
* @since 2022-08-20
*/
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_nearby_talk_reward")
@ApiModel(value="NearbyTalkReward对象", description="用户打赏流水")
public class NearbyTalkReward implements Serializable {

private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "用户uid")
    private Long uid;

    @ApiModelProperty(value = "说说id")
    private Long talkId;

    @ApiModelProperty(value = "关联id")
    private Long relatedId;

    @ApiModelProperty(value = "明细类型： 0说说")
    private Integer detailType;

    @ApiModelProperty(value = "打赏留言")
    private String leaveMessage;

    @ApiModelProperty(value = "明细详情：（短剧名+分集序号）")
    private String detailDesc;


    @ApiModelProperty(value = "打赏的密币数")
    private Integer coinAmount;

    @ApiModelProperty(value = "是否已读 1是0否")
    private Integer status;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createAt;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updateAt;
    @ApiModelProperty(value = "是否匿名打赏 1是 0否，默认不传")
    private Integer anonymity;
    
}
