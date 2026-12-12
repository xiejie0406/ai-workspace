package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.NodeCatalog;
/** 原公开复制的执行上下文重绑定；业务输入与子流程目标不递归替换。 */
final class PublicCanvasCopy {
    private PublicCanvasCopy(){}
    static void normalize(JSONObject canvas,String newParentFlowId){
        if(canvas==null)throw new ServiceException("公开画布缺失",409);var nodes=canvas.getJSONArray("nodes");if(nodes==null)return;
        for(Object raw:nodes)if(raw instanceof JSONObject node){Object rawData=node.get("data");var data=rawData instanceof JSONObject object?object:rawData instanceof String text?JSON.parseObject(text):null;if(data==null)continue;
            Object rawParams=data.get("nodeParam");var params=rawParams instanceof JSONObject object?object:rawParams instanceof String text?JSON.parseObject(text):null;if(params==null)continue;
            Object uid=params.get("uid");if(uid!=null && !(uid instanceof String))throw new ServiceException("原节点发起者字段无效",400);if(uid instanceof String)params.put("uid","");
            if(newParentFlowId!=null && params.get("flowId")!=null){String kind=NodeCatalog.typeOf(node.getString("id"));if(!"flow".equals(kind))params.put("flowId",newParentFlowId);
                // 原commonConfig全局ProviderApp在若依没有对应事实；工具标签由固定工具版本独立授权。
                if(!"plugin".equals(kind))params.put("appId","");
            }
            if(rawParams instanceof String)data.put("nodeParam",params.toJSONString(JSONWriter.Feature.WriteMapNullValue));if(rawData instanceof String)node.put("data",data.toJSONString(JSONWriter.Feature.WriteMapNullValue));
        }
    }
}
