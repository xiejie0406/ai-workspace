package com.ruoyi.medical.legacy.uniapp.entity.paramvo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class AddAppointmentVo {
    private String price;
    private String name;
    private String docname;

    private String number;
    private String patientId;
    private Long did;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date app_date;



}
