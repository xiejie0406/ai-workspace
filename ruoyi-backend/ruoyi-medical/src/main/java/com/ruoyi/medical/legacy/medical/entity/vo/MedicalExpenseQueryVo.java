package com.ruoyi.medical.legacy.medical.entity.vo;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
public class MedicalExpenseQueryVo implements Serializable {

    private static final long serialVersionUID = 1L;


    private Long id;

    private String type;

    private Long opatientId;

}
