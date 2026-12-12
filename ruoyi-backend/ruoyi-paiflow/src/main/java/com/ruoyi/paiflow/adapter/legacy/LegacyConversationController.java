package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ConversationService;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@RestController
@RequestMapping("/paiflow/legacy")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyConversationController {
    private final ConversationService conversations;
    public LegacyConversationController(ConversationService conversations){this.conversations=conversations;}
    @PostMapping("/chat-list/all-chat-list") public LegacyResult<List<JSONObject>> list(@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(conversations.list(space));}
    @PostMapping("/chat-list/v1/create-chat-list") public LegacyResult<JSONObject> create(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(conversations.create(space,body));}
    @PostMapping("/chat-list/v1/del-chat-list") public LegacyResult<Boolean> delete(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(conversations.delete(space,ConversationId.positive(body.get("chatListId"))));}
    @PostMapping("/chat-restart/restart") public LegacyResult<JSONObject> restart(@RequestHeader(value="space-id",required=false)String space,@RequestParam long chatId){return LegacyResult.success(conversations.restart(space,chatId));}
    @GetMapping("/chat-list/v1/get-bot-info") public LegacyResult<JSONObject> botInfo(@RequestHeader(value="space-id",required=false)String space,@RequestParam long botId,@RequestParam(required=false)String workflowVersion){return LegacyResult.success(conversations.botInfo(space,botId,workflowVersion));}
    @GetMapping("/workflow/web/info") public LegacyResult<JSONObject> webInfo(@RequestHeader(value="space-id",required=false)String space,@RequestParam long botId){return LegacyResult.success(conversations.workflowWebInfo(space,botId));}
    @GetMapping("/chat-message/clear") public LegacyResult<JSONObject> clear(@RequestHeader(value="space-id",required=false)String space,@RequestParam long chatId,@RequestParam long botId){return LegacyResult.success(conversations.clear(space,chatId,botId));}
    private static class ConversationId {
        static long positive(Object value){try{String raw=String.valueOf(value);if(raw.matches("[1-9][0-9]{0,18}"))return Long.parseLong(raw);}catch(NumberFormatException ignored){}throw new com.ruoyi.common.exception.ServiceException("会话编号无效",400);}
    }
}
