package com.ruoyi.mixun.dto.business;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/22 14:00
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class ConsumeListReply1 {

    @ApiModelProperty("消费信息")
    private List<ConsumeInfo> consumeInfos;

    @ApiModel
    @Data
    public static class ConsumeInfo{
        @ApiModelProperty("消费名称")
        private String consumeName;
        @ApiModelProperty("消费金额")
        private String consumeAmount;
        @ApiModelProperty("消费日期")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
        @JsonSerialize(using = LocalDateTimeSerializer.class)
        @JsonDeserialize(using = LocalDateTimeDeserializer.class)
        private LocalDateTime consumeDate;
    }
}
