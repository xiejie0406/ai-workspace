package com.ruoyi.mixun.dto.business;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
public class HomeScreenplayDetailDto {

    @NotNull(message = "id不能为空")
    private Long id;

}
