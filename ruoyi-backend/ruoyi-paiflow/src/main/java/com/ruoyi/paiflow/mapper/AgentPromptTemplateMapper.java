package com.ruoyi.paiflow.mapper;
import com.ruoyi.paiflow.domain.PromptRecord;
import java.util.List;
/** 原Agent模板复用中心提示词唯一表kind=3，只读投影。 */
public interface AgentPromptTemplateMapper { List<PromptRecord> templates(); }
