package com.ruoyi.mixun.feignclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class ResultDto implements Serializable {

    private Boolean result;

}
