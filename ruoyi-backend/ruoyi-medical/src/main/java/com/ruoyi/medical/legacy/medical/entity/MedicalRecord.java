package com.ruoyi.medical.legacy.medical.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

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
@TableName("medical_record")
public class MedicalRecord  extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

//    @TableId(value = "id", type = IdType.AUTO)

    private Long opatientId;

    private Long docId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date oconsultationDate;

    private String result;

    private String oprescription;


    public Long getOpatientId() {
        return opatientId;
    }

    public void setOpatientId(Long opatientId) {
        this.opatientId = opatientId;
    }
    public Long getDocId() {
        return docId;
    }

    public void setDocId(Long docId) {
        this.docId = docId;
    }
    public Date getOconsultationDate() {
        return oconsultationDate;
    }

    public void setOconsultationDate(Date oconsultationDate) {
        this.oconsultationDate = oconsultationDate;
    }
    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }
    public String getOprescription() {
        return oprescription;
    }

    public void setOprescription(String oprescription) {
        this.oprescription = oprescription;
    }

    @Override
    public String toString() {
        return "MedicalRecord{" +

            ", opatientId=" + opatientId +
            ", docId=" + docId +
            ", oconsultationDate=" + oconsultationDate +
            ", result=" + result +
            ", oprescription=" + oprescription +
        "}";
    }
}
