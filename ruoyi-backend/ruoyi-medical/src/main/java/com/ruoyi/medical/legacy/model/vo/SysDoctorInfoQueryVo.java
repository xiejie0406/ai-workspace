package com.ruoyi.medical.legacy.model.vo;

import lombok.Data;

import java.util.Date;

/**
 * @author : xiejie
 * @date : 2024/3/20 10:33
 * @modyified By :
 */

@Data
public class SysDoctorInfoQueryVo {
    private static final long serialVersionUID = 1L;


    private Long dept_id;
    private String name;

    @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date work;

}
