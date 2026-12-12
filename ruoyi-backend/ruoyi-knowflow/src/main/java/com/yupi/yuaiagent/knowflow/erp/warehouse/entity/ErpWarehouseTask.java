package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_warehouse_task")
public class ErpWarehouseTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskNo;
    private String sourceDraftNo;
    private String taskType;
    private String title;
    private String priority;
    private String status;
    private String target;
    private String suggestion;
    private String assigneeName;
    private String confirmedBy;
    private LocalDateTime confirmedAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private String cancelledReason;
    private String payloadJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
