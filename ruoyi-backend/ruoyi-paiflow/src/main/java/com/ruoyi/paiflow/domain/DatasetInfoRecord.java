package com.ruoyi.paiflow.domain;

import java.time.LocalDateTime;

/** 原个人文档DatasetInfo，独立于Repo；status=2只是原处理状态，不是新执行器可用证明。 */
public class DatasetInfoRecord {
 private Long id,spaceId,ownerUserId,revision;
 private String name,description,legacyIndex,sourceInstance,legacyUid;
 private Long legacyId;
 private Integer fileNum,status;
 private LocalDateTime createTime,updateTime;
 public Long getId(){return id;}public void setId(Long v){id=v;}
 public Long getSpaceId(){return spaceId;}public void setSpaceId(Long v){spaceId=v;}
 public Long getOwnerUserId(){return ownerUserId;}public void setOwnerUserId(Long v){ownerUserId=v;}
 public Long getRevision(){return revision;}public void setRevision(Long v){revision=v;}
 public String getName(){return name;}public void setName(String v){name=v;}
 public String getDescription(){return description;}public void setDescription(String v){description=v;}
 public String getLegacyIndex(){return legacyIndex;}public void setLegacyIndex(String v){legacyIndex=v;}
 public String getSourceInstance(){return sourceInstance;}public void setSourceInstance(String v){sourceInstance=v;}
 public String getLegacyUid(){return legacyUid;}public void setLegacyUid(String v){legacyUid=v;}
 public Long getLegacyId(){return legacyId;}public void setLegacyId(Long v){legacyId=v;}
 public Integer getFileNum(){return fileNum;}public void setFileNum(Integer v){fileNum=v;}
 public Integer getStatus(){return status;}public void setStatus(Integer v){status=v;}
 public LocalDateTime getCreateTime(){return createTime;}public void setCreateTime(LocalDateTime v){createTime=v;}
 public LocalDateTime getUpdateTime(){return updateTime;}public void setUpdateTime(LocalDateTime v){updateTime=v;}
}
