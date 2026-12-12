package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.domain.DatasetInfoRecord;
import com.ruoyi.paiflow.mapper.DatasetInfoMapper;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.AgentKnowledgeBindingService.*;

/** 显式旧来源迁移入口，仅供受控迁移程序使用；没有公开HTTP导入端口，不读取原外部数据库。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class DatasetInfoMigrationService {
 private final DatasetInfoMapper mapper;private final IdentityMappingService identities;private final ResourceAccessService access;private final ObjectProvider<KnowledgeResourceService> knowledge;
 public DatasetInfoMigrationService(DatasetInfoMapper mapper,IdentityMappingService identities,ResourceAccessService access,ObjectProvider<KnowledgeResourceService> knowledge){this.mapper=mapper;this.identities=identities;this.access=access;this.knowledge=knowledge;}
 public record LegacyDataset(String sourceInstance,String legacyUid,long legacyId,String name,String description,int fileNum,int status,LocalDateTime createTime,LocalDateTime updateTime){}
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public long importDataset(long personalSpace,LegacyDataset source){
  if(source==null)throw fail("旧个人文档记录不能为空",400);String instance=text(source.sourceInstance(),128),uid=text(source.legacyUid(),255);if(source.legacyId()<1||source.fileNum()<0||!Set.of(-1,0,1,2,3).contains(source.status())||source.createTime()==null||source.updateTime()==null||source.updateTime().isBefore(source.createTime()))throw fail("旧个人文档字段无效",400);
  long owner=owner(uid);var space=access.requireSpace(personalSpace,"paiflow:knowledge:edit",2,true);if(!space.isDefaultPersonal()||!Objects.equals(space.getOwnerUserId(),owner))throw fail("旧个人文档只能迁入已映射用户默认个人域",403);
  String name=text(source.name(),255),description=source.description()==null?"":source.description();if(description.length()>65535)throw fail("旧文档描述超限",413);
  String index=uid+"_"+source.legacyId();if(index.length()>512)throw fail("旧个人索引标识超限",400);String hash=RunJsonBoundary.hashFull(JSONObject.of("kind",DATASET,"uid",uid,"id",source.legacyId(),"name",name,"description",description,"fileNum",source.fileNum(),"status",source.status(),"createTime",source.createTime().toString(),"updateTime",source.updateTime().toString()));
  var previous=mapper.source(instance,uid,DATASET,source.legacyId());if(previous!=null){same(previous,owner,personalSpace,hash);var row=mapper.lock(id(previous.get("targetId")));if(row==null||!Objects.equals(row.getSpaceId(),personalSpace)||!Objects.equals(row.getOwnerUserId(),owner))throw fail("旧个人文档映射目标缺失或归属变化",409);return row.getId();}
  var row=new DatasetInfoRecord();row.setSpaceId(personalSpace);row.setOwnerUserId(owner);row.setName(name);row.setDescription(description);row.setFileNum(source.fileNum());row.setStatus(source.status());row.setSourceInstance(instance);row.setLegacyUid(uid);row.setLegacyId(source.legacyId());row.setLegacyIndex(index);row.setRevision(0L);row.setCreateTime(source.createTime());row.setUpdateTime(source.updateTime());if(mapper.insert(row)!=1||row.getId()==null)throw fail("旧个人文档迁移保存失败",500);mapping(instance,uid,DATASET,source.legacyId(),row.getId(),owner,personalSpace,hash);owner(uid);access.requireSpace(personalSpace,"paiflow:knowledge:edit",2,false);return row.getId();
 }
 /** 原Repo必须先经正式知识迁移形成目标，再登记显式映射，绝不把旧ID直接作为新ID。 */
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public void mapRepo(String instance,String uid,long legacyId,long targetRepo,long space,String expectedSourceHash){instance=text(instance,128);uid=text(uid,255);if(legacyId<1||targetRepo<1||expectedSourceHash==null||!expectedSourceHash.matches("[0-9a-f]{64}"))throw fail("旧Repo来源映射无效",400);long owner=owner(uid);access.requireSpace(space,"paiflow:knowledge:edit",2,true);var service=knowledge.getIfAvailable();if(service==null)throw fail("正式Repo服务未装配",503);var selected=service.selection(Long.toString(space),null,true);var repo=service.repo(selected,targetRepo,true);if(!Objects.equals(repo.getOwnerUserId(),owner)||!Objects.equals(repo.getSpaceId(),space))throw fail("Repo映射目标与已映射所有者不一致",403);var previous=mapper.source(instance,uid,REPO,legacyId);if(previous!=null){same(previous,owner,space,expectedSourceHash);if(id(previous.get("targetId"))!=targetRepo)throw fail("旧Repo来源已经映射到其他目标",409);return;}mapping(instance,uid,REPO,legacyId,targetRepo,owner,space,expectedSourceHash);owner(uid);}
 /** 迁移Agent关联时必须明确来源类型；未映射直接失败，不能按当前表同号猜测。 */
 public long resolve(String instance,String uid,String kind,long legacyId,long space){instance=text(instance,128);uid=text(uid,255);if(!Set.of(DATASET,REPO).contains(kind)||legacyId<1)throw fail("旧知识来源类型或ID无效",400);long owner=owner(uid);access.requireSpace(space,"paiflow:knowledge:query",3,false);var mapped=mapper.source(instance,uid,kind,legacyId);if(mapped==null||id(mapped.get("ownerUserId"))!=owner||id(mapped.get("spaceId"))!=space)throw fail("旧知识来源尚未显式映射到当前域",404);return id(mapped.get("targetId"));}
 /** 原BotDataset与BotDatasetMaas分别转当前类型；之后仍须走AgentService正常保存/权限/版本固定。 */
 public JSONObject agentReferences(String instance,String uid,long space,List<Long> datasetList,List<Long> maasDatasetList){var result=new JSONObject();for(String kind:List.of(DATASET,REPO)){var supplied=DATASET.equals(kind)?datasetList:maasDatasetList;if(supplied==null)supplied=List.of();if(supplied.size()>100||new HashSet<>(supplied).size()!=supplied.size())throw fail("旧智能体知识关联重复或超限",400);var converted=new ArrayList<Long>();for(Long legacy:supplied){if(legacy==null)throw fail("旧智能体知识关联ID不能为空",400);converted.add(resolve(instance,uid,kind,legacy,space));}result.put(DATASET.equals(kind)?"datasetList":"maasDatasetList",converted);}return result;}
 private long owner(String uid){long owner=identities.resolveReference(uid);if(identities.current().getUserId()!=owner)throw fail("迁移必须以已映射的当前平台主体执行",403);return owner;}
 private void mapping(String instance,String uid,String kind,long legacy,long target,long owner,long space,String hash){var row=new LinkedHashMap<String,Object>();row.put("sourceInstance",instance);row.put("legacyUid",uid);row.put("sourceKind",kind);row.put("legacyId",legacy);row.put("targetId",target);row.put("ownerUserId",owner);row.put("spaceId",space);row.put("sourceHash",hash);if(mapper.insertSource(row)!=1)throw fail("旧知识来源映射保存失败",500);}
 private static void same(Map<String,Object> previous,long owner,long space,String hash){if(id(previous.get("ownerUserId"))!=owner||id(previous.get("spaceId"))!=space||!Objects.equals(previous.get("sourceHash"),hash))throw fail("相同旧知识来源已有不同迁移内容或目标归属",409);}
 private static String text(String value,int max){if(value==null||value.isBlank()||value.length()>max||value.codePoints().anyMatch(c->c<32||c==127))throw fail("旧知识来源标识或名称无效",400);return value;}
}
