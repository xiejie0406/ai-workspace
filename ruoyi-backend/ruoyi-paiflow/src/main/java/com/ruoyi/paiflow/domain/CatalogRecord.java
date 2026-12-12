package com.ruoyi.paiflow.domain;

/** 广场显式公开的展示字段；不公开提示词、画布、凭据或运行输入。 */
public class CatalogRecord {
    private Long id,agentId,spaceId,ownerUserId,workflowVersionId,revision;
    private String preparationId,name,description,avatar,creatorName,state;
    private Integer botType,version;
    private Boolean favorite,allowCopy;
    private String tagsJson="[]",visibility="PUBLIC";
    public String getTagsJson(){return tagsJson;}public void setTagsJson(String v){tagsJson=v;}
    public String getVisibility(){return visibility;}public void setVisibility(String v){visibility=v;}
    public Boolean getAllowCopy(){return allowCopy;} public void setAllowCopy(Boolean v){allowCopy=v;}
    public Long getId(){return id;} public void setId(Long v){id=v;}
    public Long getAgentId(){return agentId;} public void setAgentId(Long v){agentId=v;}
    public Long getSpaceId(){return spaceId;} public void setSpaceId(Long v){spaceId=v;}
    public Long getOwnerUserId(){return ownerUserId;} public void setOwnerUserId(Long v){ownerUserId=v;}
    public Long getWorkflowVersionId(){return workflowVersionId;} public void setWorkflowVersionId(Long v){workflowVersionId=v;}
    public Long getRevision(){return revision;} public void setRevision(Long v){revision=v;}
    public String getPreparationId(){return preparationId;} public void setPreparationId(String v){preparationId=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public String getAvatar(){return avatar;} public void setAvatar(String v){avatar=v;}
    public String getCreatorName(){return creatorName;} public void setCreatorName(String v){creatorName=v;}
    public String getState(){return state;} public void setState(String v){state=v;}
    public Integer getBotType(){return botType;} public void setBotType(Integer v){botType=v;}
    public Integer getVersion(){return version;} public void setVersion(Integer v){version=v;}
    public Boolean getFavorite(){return favorite;} public void setFavorite(Boolean v){favorite=v;}
}
