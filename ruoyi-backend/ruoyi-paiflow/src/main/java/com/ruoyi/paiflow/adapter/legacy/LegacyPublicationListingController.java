package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.PublicationListingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy/publish/bots")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyPublicationListingController {
    private final PublicationListingService publications;
    public LegacyPublicationListingController(PublicationListingService publications){this.publications=publications;}
    @GetMapping
    public LegacyResult<JSONObject> list(@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="10")int size,@RequestParam(required=false)String keyword,@RequestParam(required=false)String publishStatus,@RequestParam(required=false)Integer version,@RequestParam(defaultValue="createTime")String sortField,@RequestParam(defaultValue="DESC")String sortDirection){return LegacyResult.success(publications.list(space,page,size,keyword,publishStatus,version,sortField,sortDirection));}
    @GetMapping("/{botId}/trace")
    public LegacyResult<Void> trace(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space){publications.requireTrace(botId,space);return LegacyResult.success(null);}
}
