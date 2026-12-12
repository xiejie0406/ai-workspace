package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.adapter.legacy.LegacyDebugStreamService;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowStreamCodec;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/**
 * 正式消息/辅助生成共用的已接受运行帧读取。调用者须先后核对实际业务权限与归属。
 * 不授予身份、费用或执行许可，不改变Run状态，不用Worker自报或浏览器显示历史补齐缺帧。
 */
public final class AcceptedRunFrames {
    private AcceptedRunFrames(){}
    public record Snapshot(RunRecord run,JSONObject assignment,List<LegacyDebugStreamService.StreamFrame> frames){}
    public static Snapshot read(RunMapper runs,CheckpointMapper checkpoints,String id,long owner,long space,long version){
        var run=runs.find(id);
        if(run==null||!Objects.equals(run.getSpaceId(),space)||!Objects.equals(run.getOwnerUserId(),owner)||!Objects.equals(run.getWorkflowVersionId(),version))throw error("运行来源与当前业务归属不一致",409);
        RunJsonCodec.require(run);var task=JSON.parseObject(run.getAssignmentJson());
        if(task==null||task.containsKey("dataEnvironment")&&task.getIntValue("dataEnvironment")!=2)throw error("正式运行来源或数据环境不一致",409);
        var events=runs.eventsThrough(id,0,run.getLastEventSeq(),1001);if(events.size()>1000)throw error("运行事件超过读取预算",413);
        var frames=new ArrayList<LegacyDebugStreamService.StreamFrame>();long expected=1;boolean terminalProved=false;
        for(var event:events){
            var packet=JSON.parseObject(event.eventJson());
            if(event.seq()!=expected++||packet==null||packet.getLongValue("seq")!=event.seq())throw error("运行事件水位不一致或来源缺失",409);
            var payload=packet.getJSONObject("payload");var checkpoint="checkpoint".equals(packet.get("eventType"))&&payload!=null?checkpoints.find(payload.getString("checkpointId")):null;
            var frame=LegacyWorkflowStreamCodec.project(run,packet,checkpoint);if(frame==null)continue;
            if(event.seq()==run.getLastEventSeq()&&Objects.equals(packet.get("eventType"),"COMPLETED".equals(run.getState())?"run.completed":"CANCELLED".equals(run.getState())?"run.cancelled":"run.failed"))terminalProved=true;
            frames.add(new LegacyDebugStreamService.StreamFrame(id+":"+event.seq(),frame));
        }
        if(expected-1!=run.getLastEventSeq())throw error("运行事件来源不完整，不能以截断内容冒充完整历史",503);
        if(Set.of("COMPLETED","FAILED","CANCELLED","EFFECT_UNKNOWN").contains(run.getState())&&!terminalProved)throw error("运行终态缺少同一水位的中心事件证明",409);
        return new Snapshot(run,task,List.copyOf(frames));
    }
}
