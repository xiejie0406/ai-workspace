package com.ruoyi.paiagent.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AgentPlanWebSearchMcpRequest {

    private String name;

    private String description;

    @NotBlank(message = "联网搜索托管密钥用途不能为空")
    private String secretRef;
}
