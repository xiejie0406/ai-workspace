package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.KnowledgeRecord;
import com.ruoyi.paiflow.mapper.KnowledgeMapper;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.*;
/** 检索快照/外部请求/当前权限回读分开，网络不持中心事务；返回前再次核版本与撤权。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","knowledge.enabled"},havingValue="true")
public class KnowledgeSearchService {
 private final KnowledgeResourceService knowledge;private final KnowledgeMapper mapper;private final ObjectProvider<KnowledgeResourceService.KnowledgeProcessingPort> ports;private final TransactionTemplate tx;
 public KnowledgeSearchService(KnowledgeResourceService knowledge,KnowledgeMapper mapper,ObjectProvider<KnowledgeResourceService.KnowledgeProcessingPort> ports,PlatformTransactionManager manager){this.knowledge=knowledge;this.mapper=mapper;this.ports=ports;tx=new TransactionTemplate(manager);tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);}
 record Snapshot(KnowledgeRecord repo,List<KnowledgeRecord> files){}
 public List<JSONObject> search(DefaultPersonalSpaceService.Selection scope,JSONObject body){if(TransactionSynchronizationManager.isActualTransactionActive())throw new ServiceException("知识网络检索不能持数据库事务",500);long id=KnowledgeResourceService.id(body.containsKey("id")?body.get("id"):body.get("repoId"));String query=DataResourceService.text(body.get("query"),8000,"检索问题");int top=body.getIntValue("topK",5);if(top<1||top>100)throw new ServiceException("TopK须为1至100",400);var port=ports.getIfAvailable();if(port==null)throw new ServiceException("知识检索端口尚未配置",503);var fixed=tx.execute(status->{var r=knowledge.repo(scope,id,false);if(r.getEnabled()!=1)throw new ServiceException("知识库已停用",409);var rows=mapper.files(id);if(rows.size()>10000)throw new ServiceException("知识文件目录超预算",413);var files=rows.stream().filter(f->f.getIsFile()==1&&f.getEnabled()==1&&"INDEXED".equals(f.getState())).toList();if(files.isEmpty())throw new ServiceException("当前知识库没有已完成索引的文件",409);port.requireAvailable("SEARCH",r,files);return new Snapshot(r,files);});var result=port.search(fixed.repo(),query,top,fixed.files());if(result==null||result.size()>top)throw new ServiceException("知识检索回执无效",502);RunJsonBoundary.check(result,2*1024*1024);return tx.execute(status->{var r=knowledge.repo(scope,id,false);if(!Objects.equals(r.getRevision(),fixed.repo().getRevision())||r.getEnabled()!=1)throw new ServiceException("知识库权限或版本已变化",409);Map<Long,KnowledgeRecord> allowed=new HashMap<>();for(var f:fixed.files()){var current=knowledge.file(scope,f.getId(),false);if(current.getEnabled()!=1||!"INDEXED".equals(current.getState())||!Objects.equals(current.getRevision(),f.getRevision())||!Objects.equals(current.getIndexDocumentId(),f.getIndexDocumentId()))throw new ServiceException("检索期间知识文件权限或索引版本变化",409);allowed.put(f.getId(),f);}for(var hit:result)if(hit==null||!allowed.containsKey(KnowledgeResourceService.id(hit.get("fileId"))))throw new ServiceException("知识检索返回未授权文件",502);var history=new KnowledgeRecord();history.setRepoId(id);history.setOwnerUserId(scope.ownerUserId());history.setQuery(query);history.setResponseJson(JSON.toJSONString(result));if(mapper.insertHit(history)!=1)throw new ServiceException("知识检索记录保存失败",500);return result;});}
}
