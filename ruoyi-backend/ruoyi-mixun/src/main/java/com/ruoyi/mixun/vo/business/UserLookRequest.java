package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserLookRequest implements Serializable {

    @NotNull(message = "被我查看的uid不能为空")
    @ApiModelProperty(value = "被我查看的uid")
    private Long targetUid;


}
