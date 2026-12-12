package com.ruoyi.medical.legacy.model.vo;

import lombok.Data;

/**
 * @author : xiejie
 * @date : 2024/3/20 10:33
 * @modyified By :
 */

@Data
public class SysAppointmentInfoQueryVo {
    private static final long serialVersionUID = 1L;

    // private String keyword;
    //
    // private String createTimeBegin;
    // private String createTimeEnd;
    //
    // private Long roleId;
    private Long p_id;
    private Long d_id;
    private String type;

    private Integer status;

}
