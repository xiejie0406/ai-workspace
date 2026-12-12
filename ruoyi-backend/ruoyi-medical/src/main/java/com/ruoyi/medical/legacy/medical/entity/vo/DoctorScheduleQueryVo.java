package com.ruoyi.medical.legacy.medical.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

@Getter
@Setter
public class DoctorScheduleQueryVo implements Serializable {

    private static final long serialVersionUID = 1L;


    private Long doctorId;

    private Long departmentId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduleStart;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduleEnd;

}
