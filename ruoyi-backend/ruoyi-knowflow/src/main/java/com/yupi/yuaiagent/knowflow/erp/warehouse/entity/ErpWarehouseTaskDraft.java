package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_warehouse_task_draft")
public class ErpWarehouseTaskDraft {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String draftNo;
    private String taskType;
    private String title;
    private String priority;
    private String status;
    private String target;
    private String suggestion;
    private String payloadJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
