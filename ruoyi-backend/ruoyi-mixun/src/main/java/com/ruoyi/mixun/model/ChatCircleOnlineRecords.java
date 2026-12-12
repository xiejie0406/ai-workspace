package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithTime;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户进出圈子记录
 *
 * @author ruoyi
 * @date 2023-01-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ChatCircleOnlineRecords对象", description = "用户进出圈子记录 ")
@TableName("w_chat_circle_online_records")
public class ChatCircleOnlineRecords extends SuperEntityWithTime {
    private static final long serialVersionUID = 1L;

    /**
     * 我的uid
     */
    @Excel(name = "我的uid")
    private String uids;

//    圈子类型 1附近聊 2圈子聊
    private Integer type;

    /**
     * 被我查看的uid
     */
    @Excel(name = "圈子id")
    private String circleId;

}
