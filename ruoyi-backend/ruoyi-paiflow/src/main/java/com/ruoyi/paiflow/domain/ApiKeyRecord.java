package com.ruoyi.paiflow.domain;
/** 调用凭据只保存散列；配额与平台用户/空间绑定。 */
public class ApiKeyRecord {
    private String id,tokenHash,tokenPrefix,name,description,state;
    private Long spaceId,ownerUserId,revision,requestLimit,usedRequests,windowSeconds;
    private java.util.Date windowStartedAt,createTime,expiresAt;
    public java.util.Date getExpiresAt(){return expiresAt;}public void setExpiresAt(java.util.Date v){expiresAt=v;}
    public String getId(){return id;}public void setId(String v){id=v;}
    public String getTokenHash(){return tokenHash;}public void setTokenHash(String v){tokenHash=v;}
    public String getTokenPrefix(){return tokenPrefix;}public void setTokenPrefix(String v){tokenPrefix=v;}
    public String getName(){return name;}public void setName(String v){name=v;}
    public String getDescription(){return description;}public void setDescription(String v){description=v;}
    public String getState(){return state;}public void setState(String v){state=v;}
    public Long getSpaceId(){return spaceId;}public void setSpaceId(Long v){spaceId=v;}
    public Long getOwnerUserId(){return ownerUserId;}public void setOwnerUserId(Long v){ownerUserId=v;}
    public Long getRevision(){return revision;}public void setRevision(Long v){revision=v;}
    public Long getRequestLimit(){return requestLimit;}public void setRequestLimit(Long v){requestLimit=v;}
    public Long getUsedRequests(){return usedRequests;}public void setUsedRequests(Long v){usedRequests=v;}
    public Long getWindowSeconds(){return windowSeconds;}public void setWindowSeconds(Long v){windowSeconds=v;}
    public java.util.Date getWindowStartedAt(){return windowStartedAt;}public void setWindowStartedAt(java.util.Date v){windowStartedAt=v;}
    public java.util.Date getCreateTime(){return createTime;}public void setCreateTime(java.util.Date v){createTime=v;}
}
