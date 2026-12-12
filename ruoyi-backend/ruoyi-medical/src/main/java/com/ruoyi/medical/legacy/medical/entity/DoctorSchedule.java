package com.ruoyi.medical.legacy.medical.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.medical.legacy.model.base.BaseEntity;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
@Data
@TableName("doctor_schedule")
public class DoctorSchedule extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

//    @TableId(value = "schedule_id", type = IdType.AUTO)
//    private Long scheduleId;

    private Long doctorId;

    private Long departmentId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduleStart;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduleEnd;

    @TableField(exist = false)
    private String deptName;


    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }
    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public Date getScheduleStart() {
        return scheduleStart;
    }

    public void setScheduleStart(Date scheduleStart) {
        this.scheduleStart = scheduleStart;
    }

    public Date getScheduleEnd() {
        return scheduleEnd;
    }

    public void setScheduleEnd(Date scheduleEnd) {
        this.scheduleEnd = scheduleEnd;
    }

    @Override
    public String toString() {
        return "DoctorSchedule{" +

                ", doctorId=" + doctorId +
                ", departmentId=" + departmentId +
                ", scheduleStart=" + scheduleStart +
                ", scheduleEnd=" + scheduleEnd +
                '}';
    }


}
