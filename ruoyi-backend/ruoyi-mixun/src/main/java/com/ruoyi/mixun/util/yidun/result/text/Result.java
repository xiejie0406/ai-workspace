
package com.ruoyi.mixun.util.yidun.result.text;

import java.util.List;

public class Result {
    /**
     * 检测结果，0：通过，1：嫌疑，2：不通过
     */
    private Long action;
    private List<Label> labels;
    private String taskId;

    public Long getAction() {
        return action;
    }

    public void setAction(Long action) {
        this.action = action;
    }

    public List<Label> getLabels() {
        return labels;
    }

    public void setLabels(List<Label> labels) {
        this.labels = labels;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

}
