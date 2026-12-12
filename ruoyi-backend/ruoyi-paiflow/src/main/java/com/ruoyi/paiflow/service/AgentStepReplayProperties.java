package com.ruoyi.paiflow.service;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
/** 本机私有编译器显式配置；路径只来自服务配置，不接受HTTP/Worker传入。 */
@Component
@ConfigurationProperties(prefix="paiflow.agent-step-replay")
public class AgentStepReplayProperties {
 private boolean enabled;
 private String executable,entrypoint;
 private int timeoutSeconds=20;
 public boolean isEnabled(){return enabled;}public void setEnabled(boolean value){enabled=value;}
 public String getExecutable(){return executable;}public void setExecutable(String value){executable=value;}
 public String getEntrypoint(){return entrypoint;}public void setEntrypoint(String value){entrypoint=value;}
 public int getTimeoutSeconds(){return timeoutSeconds;}public void setTimeoutSeconds(int value){timeoutSeconds=value;}
}
