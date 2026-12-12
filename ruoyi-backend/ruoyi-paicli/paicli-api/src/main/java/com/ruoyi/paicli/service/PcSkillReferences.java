package com.ruoyi.paicli.service;

import com.ruoyi.paicli.domain.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 正式附件只写中心；references存已登记的scripts/assets等安全相对文本，referenceOverlay仅存references下的个人Markdown补充。 */
final class PcSkillReferences {
    private static final int MAX_FILE_BYTES=64*1024, MAX_TOTAL_BYTES=512*1024;
    private final PcStore store; private final PcEvidence evidence;
    PcSkillReferences(PcStore s,PcEvidence e){store=s;evidence=e;}
    static String path(String file,boolean write){
        if(file==null||file.isBlank()||file.length()>512||file.indexOf('\\')>=0)throw PcException.invalid("技能附件路径非法");
        if(!write&&(file.equals("SKILL.md")||file.equals(".")))return file;
        String[] parts=file.split("/",-1);
        if(write&&(!parts[0].equals("references")||parts.length>5||parts.length<2))throw PcException.invalid("补充仅允许references下最多四层路径");
        for(String part:parts)if(!part.matches("[A-Za-z0-9][A-Za-z0-9._-]*")||part.equals(".."))throw PcException.invalid("附件路径包含越界或隐藏段");
        if(write&&!file.endsWith(".md"))throw PcException.invalid("只能保存references下的Markdown附件");
        return file;
    }
    static Map<String,String> files(Object raw){return files(raw,true);}
    static Map<String,String> files(Object raw,boolean overlay){
        Map<String,String> out=new TreeMap<>();if(raw==null)return out;
        if(!(raw instanceof Map<?,?> map)||map.size()>64)throw PcException.invalid("技能附件最多64份");
        int total=0;
        for(var entry:map.entrySet()){
            if(!(entry.getKey() instanceof String name)||!(entry.getValue() instanceof String content))throw PcException.invalid("附件须为路径和正文映射");
            path(name,overlay);if(!overlay&&(name.equals(".")||name.equals("SKILL.md")))throw PcException.invalid("附件不能替代技能正文或目录");int bytes=content.getBytes(StandardCharsets.UTF_8).length;
            if(bytes>MAX_FILE_BYTES||(total+=bytes)>MAX_TOTAL_BYTES)throw PcException.invalid("附件超过64KiB单份或512KiB总量");
            if(PcSecretPolicy.contains(content))throw PcException.invalid("附件不能包含凭据");out.put(name,content);
        }return out;
    }
    private static void combined(Map<String,String> base,Map<String,String> overlay){
        Set<String> names=new HashSet<>(base.keySet());names.addAll(overlay.keySet());
        long bytes=base.values().stream().mapToLong(v->v.getBytes(StandardCharsets.UTF_8).length).sum()+overlay.values().stream().mapToLong(v->v.getBytes(StandardCharsets.UTF_8).length).sum();
        if(names.size()>64||bytes>MAX_TOTAL_BYTES)throw PcException.invalid("附件合计最多64份和512KiB");
    }
    static void validateConfiguration(Map<String,Object> data){
        Map<String,String> base=files(data.get("references"),false),overlay=files(data.get("referenceOverlay"));combined(base,overlay);
        if(data.containsKey("references"))data.put("references",base);if(data.containsKey("referenceOverlay"))data.put("referenceOverlay",overlay);
    }
    /** 与执行器使用同一解析源码，不能让中心批准一个执行器必然拒绝的正文。 */
    static void validateContent(String name,String content){
        var parsed=com.paicli.skill.SkillFrontmatterParser.parse(content);
        if(!parsed.warnings().isEmpty())throw PcException.invalid("Skill正文格式非法："+String.join("；",parsed.warnings()));
        if(!name.equals(Objects.toString(parsed.frontmatter().get("name"),"")))throw PcException.invalid("Skill正文frontmatter的name须与登记名称一致");
    }
    static String fingerprint(PcStore store,PcRecord row){
        Map<String,Object> data=store.data(row);long version=data.get("configurationVersion") instanceof Number n?n.longValue():row.getVersion();
        Map<String,Object> identity=new LinkedHashMap<>(Map.of("id",String.valueOf(row.getId()),"version",String.valueOf(version),"sha256",PcJson.text(data,"sha256")));
        Map<String,String> base=files(data.get("references"),false),overlay=files(data.get("referenceOverlay"));combined(base,overlay);
        if(!base.isEmpty()||!overlay.isEmpty())identity.put("referencesHash",store.json.hash(Map.of("references",base,"referenceOverlay",overlay)));
        return store.json.hash(identity);
    }
    static void validateArguments(String tool,Map<String,Object> args){
        if(!PcJson.text(args,"name").matches("[a-z0-9][a-z0-9-]{0,127}"))throw PcException.invalid("技能名称须为kebab-case");
        boolean write=tool.equals("save_skill_reference");if(write||args.containsKey("file"))path(PcJson.text(args,"file"),write);
        if(write){String content=PcJson.text(args,"content").strip();if(content.isBlank()||content.length()>8000||PcSecretPolicy.contains(content))throw PcException.invalid("补充须为不含凭据的1至8000字符");if(args.containsKey("overwrite")&&!(args.get("overwrite") instanceof Boolean))throw PcException.invalid("overwrite须为布尔值");}
        else for(String field:List.of("offset","limit")){if(!args.containsKey(field))continue;long n=PcJson.number(args,field);if(n<1||n>(field.equals("limit")?2000:Integer.MAX_VALUE))throw PcException.invalid("附件分页范围非法");}
    }
    Map<String,Object> execute(PcRecord task,PcRecord call,boolean write){
        Map<String,Object> cp=store.data(call),args=PcJson.object(cp,"arguments");String tool=write?"save_skill_reference":"load_skill";
        if(!call.getKind().equals(tool)||!write&&PcJson.text(args,"file").isBlank())throw PcException.deny("消费许可不属于附件操作");validateArguments(tool,args);
        PcRecord row=PcConnectionService.approvedSkillRow(store,task.getDirectoryContextId(),PcJson.text(args,"name"));
        if(!Objects.equals(row.getOwnerId(),task.getOwnerId())||!Objects.equals(row.getDirectoryContextId(),task.getDirectoryContextId()))throw PcException.deny("技能资料不属于本任务用户和目录");
        // 已保存实际结果的同一调用重试不再次追加；失效身份仍由入口租约检查拒绝。
        if(cp.get("skillReferenceExecution") instanceof Map<?,?>)return PcJson.object(cp,"skillReferenceExecution");
        if(!fingerprint(store,row).equals(PcJson.text(cp,"resourceHash")))throw PcException.conflict("技能或附件已变化，旧批准不能执行");
        Map<String,Object> data=store.data(row);Map<String,String> base=files(data.get("references"),false),overlay=files(data.get("referenceOverlay"));String file=PcJson.text(args,"file"),text;
        Map<String,Object> result=new LinkedHashMap<>();
        if(write){
            String body=PcJson.text(args,"content").strip()+"\n",prior=overlay.get(file);String next=Boolean.TRUE.equals(args.get("overwrite"))||prior==null?body:prior+(prior.isEmpty()?"":"\n")+body;
            overlay.put(file,next);combined(base,files(overlay));long version=data.get("referenceVersion") instanceof Number n?n.longValue()+1:1;
            data.put("referenceOverlay",overlay);data.put("referenceVersion",version);store.save(PcTable.SKILL_CONFIG,row,data);
            result.put("sha256",PcJson.digest(next));result.put("size",next.getBytes(StandardCharsets.UTF_8).length);result.put("referenceVersion",version);
            text="已保存中心个人参考资料 "+file+"；可用load_skill读取。";
            evidence.audit(task.getDirectoryContextId(),task.getOwnerId(),task.getId(),task.getSessionId(),"SKILL_REFERENCE","STORED",Map.of("toolCallId",cp.get("toolCallId"),"skillId",row.getId(),"file",file,"sha256",result.get("sha256")));
        }else{
            if(file.equals("SKILL.md"))text=PcJson.text(data,"content");
            else if(base.containsKey(file)||overlay.containsKey(file)){text=base.getOrDefault(file,"");if(overlay.containsKey(file))text+=(text.isEmpty()?"":"\n\n--- 中心个人补充 ---\n")+overlay.get(file);}
            else{Set<String> names=new TreeSet<>(base.keySet());names.addAll(overlay.keySet());names.removeIf(v->!file.equals(".")&&!v.startsWith(file+"/"));if(names.isEmpty())throw new PcException(404,"PC_SKILL_REFERENCE_NOT_FOUND","技能附件不存在");text=String.join("\n",names);}
            int offset=args.containsKey("offset")?(int)PcJson.number(args,"offset"):1,limit=args.containsKey("limit")?(int)PcJson.number(args,"limit"):2000;List<String> lines=text.lines().toList();int start=Math.min(offset-1,lines.size()),end=(int)Math.min((long)start+limit,lines.size());text=String.join("\n",lines.subList(start,end));if(end<lines.size())text+="\n[尚有后续内容，请使用offset/limit继续读取]";
        }
        result.put("name",PcJson.text(args,"name"));result.put("file",file);result.put("text",text);result.put("fingerprint",fingerprint(store,row));result.put("taskId",String.valueOf(task.getId()));
        for(String field:List.of("toolCallId","leaseId","fencingToken","version"))result.put(field,cp.get(field));
        cp.put("skillReferenceExecution",result);store.save(PcTable.TOOL_CALL,call,cp);return result;
    }
}
