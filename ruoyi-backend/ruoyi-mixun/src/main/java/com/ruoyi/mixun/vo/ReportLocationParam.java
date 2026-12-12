package com.ruoyi.mixun.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class ReportLocationParam implements Serializable {
    private String prov;
    private String city;
}
