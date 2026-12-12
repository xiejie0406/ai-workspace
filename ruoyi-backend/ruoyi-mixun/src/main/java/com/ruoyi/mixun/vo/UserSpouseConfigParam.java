package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class UserSpouseConfigParam implements Serializable {
    private static final long serialVersionUID = -6856573393414523583L;


    private String sex;
    private String age;
    @ApiModelProperty("城市")
    private String city;
    @ApiModelProperty("星座")
    private String constellation;
    @ApiModelProperty("身高")
    private String height;
    @ApiModelProperty("生肖")
    private String zodiac;

}
