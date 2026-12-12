package com.ruoyi.paiflow.domain;

/** 中心知识库、文件、分段及处理任务的持久记录；不保存供应商凭据。 */
public class KnowledgeRecord {
 private String tagsJson; public String getTagsJson(){return tagsJson;} public void setTagsJson(String v){tagsJson=v;}
 private String payloadJson; public String getPayloadJson(){return payloadJson;} public void setPayloadJson(String v){payloadJson=v;}
 private String indexDocumentId; public String getIndexDocumentId(){return indexDocumentId;} public void setIndexDocumentId(String v){indexDocumentId=v;}
    private Long id;
    public Long getId(){return id;} public void setId(Long v){id=v;}
    private Long spaceId;
    public Long getSpaceId(){return spaceId;} public void setSpaceId(Long v){spaceId=v;}
    private Long ownerUserId;
    public Long getOwnerUserId(){return ownerUserId;} public void setOwnerUserId(Long v){ownerUserId=v;}
    private Long repoId;
    public Long getRepoId(){return repoId;} public void setRepoId(Long v){repoId=v;}
    private Long parentId;
    public Long getParentId(){return parentId;} public void setParentId(Long v){parentId=v;}
    private Long fileId;
    public Long getFileId(){return fileId;} public void setFileId(Long v){fileId=v;}
    private Long revision;
    public Long getRevision(){return revision;} public void setRevision(Long v){revision=v;}
    private Long size;
    public Long getSize(){return size;} public void setSize(Long v){size=v;}
    private String name;
    public String getName(){return name;} public void setName(String v){name=v;}
    private String description;
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    private String icon;
    public String getIcon(){return icon;} public void setIcon(String v){icon=v;}
    private String color;
    public String getColor(){return color;} public void setColor(String v){color=v;}
    private String embeddedModel;
    public String getEmbeddedModel(){return embeddedModel;} public void setEmbeddedModel(String v){embeddedModel=v;}
    private String indexType;
    public String getIndexType(){return indexType;} public void setIndexType(String v){indexType=v;}
    private String tag;
    public String getTag(){return tag;} public void setTag(String v){tag=v;}
    private String sourceId;
    public String getSourceId(){return sourceId;} public void setSourceId(String v){sourceId=v;}
    private String content;
    public String getContent(){return content;} public void setContent(String v){content=v;}
    private String type;
    public String getType(){return type;} public void setType(String v){type=v;}
    private String state;
    public String getState(){return state;} public void setState(String v){state=v;}
    private String reason;
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
    private String sliceConfig;
    public String getSliceConfig(){return sliceConfig;} public void setSliceConfig(String v){sliceConfig=v;}
    private String query;
    public String getQuery(){return query;} public void setQuery(String v){query=v;}
    private String responseJson;
    public String getResponseJson(){return responseJson;} public void setResponseJson(String v){responseJson=v;}
    private String kind;
    public String getKind(){return kind;} public void setKind(String v){kind=v;}
    private Integer deleted;
    public Integer getDeleted(){return deleted;} public void setDeleted(Integer v){deleted=v;}
    private Integer enabled;
    public Integer getEnabled(){return enabled;} public void setEnabled(Integer v){enabled=v;}
    private Integer visibility;
    public Integer getVisibility(){return visibility;} public void setVisibility(Integer v){visibility=v;}
    private Integer status;
    public Integer getStatus(){return status;} public void setStatus(Integer v){status=v;}
    private Integer isFile;
    public Integer getIsFile(){return isFile;} public void setIsFile(Integer v){isFile=v;}
    private Integer chunkIndex;
    public Integer getChunkIndex(){return chunkIndex;} public void setChunkIndex(Integer v){chunkIndex=v;}
    private Integer isTop;
    public Integer getIsTop(){return isTop;} public void setIsTop(Integer v){isTop=v;}
    private Boolean enableAudit;
    public Boolean getEnableAudit(){return enableAudit;} public void setEnableAudit(Boolean v){enableAudit=v;}
    private java.time.LocalDateTime createTime;
    public java.time.LocalDateTime getCreateTime(){return createTime;} public void setCreateTime(java.time.LocalDateTime v){createTime=v;}
    private java.time.LocalDateTime updateTime;
    public java.time.LocalDateTime getUpdateTime(){return updateTime;} public void setUpdateTime(java.time.LocalDateTime v){updateTime=v;}
}
