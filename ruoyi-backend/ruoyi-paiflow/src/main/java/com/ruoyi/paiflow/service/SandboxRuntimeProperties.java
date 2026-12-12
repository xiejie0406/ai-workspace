package com.ruoyi.paiflow.service;
import java.util.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
/** 沙箱固定物理出口/镜像/主体预算由中心运维配置，画布和Worker不能提供这些值。 */
@Component @ConfigurationProperties(prefix="paiflow.sandbox")
public class SandboxRuntimeProperties {
    private boolean enabled;
    private String gatewayUrl,image,secretAlias,secretProvider="docker";
    private List<String> allowedAddresses=new ArrayList<>();
    private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
    private int maxSeconds=60,maxOutputBytes=262144,memoryMb=128,cpus=1,pids=64,maxOperations=32;
    public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}
    public String getGatewayUrl(){return gatewayUrl;}public void setGatewayUrl(String v){gatewayUrl=v;}
    public String getImage(){return image;}public void setImage(String v){image=v;}
    public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String v){secretAlias=v;}
    public String getSecretProvider(){return secretProvider;}public void setSecretProvider(String v){secretProvider=v;}
    public List<String> getAllowedAddresses(){return allowedAddresses;}public void setAllowedAddresses(List<String> v){allowedAddresses=v;}
    public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v;}
    public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v;}
    public int getMaxSeconds(){return maxSeconds;}public void setMaxSeconds(int v){maxSeconds=v;}
    public int getMaxOutputBytes(){return maxOutputBytes;}public void setMaxOutputBytes(int v){maxOutputBytes=v;}
    public int getMemoryMb(){return memoryMb;}public void setMemoryMb(int v){memoryMb=v;}
    public int getCpus(){return cpus;}public void setCpus(int v){cpus=v;}
    public int getPids(){return pids;}public void setPids(int v){pids=v;}
    public int getMaxOperations(){return maxOperations;}public void setMaxOperations(int v){maxOperations=v;}
}
