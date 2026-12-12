package com.ruoyi.mixun.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class BasicUserInfoParam implements Serializable {

    private static final long serialVersionUID = -4678912730105074429L;
    private String uid;

}
