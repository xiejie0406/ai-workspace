package com.ruoyi.medical.legacy.uniapp.entity.paramvo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class HpvVo {

    private String name;
    private String gender;
    private String idCard;
    private String hpvId;
    private String phone;
    private String price;
    private String type;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date app_date;

}
