package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.CatalogService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyCatalogController {
    private final CatalogService catalog;
    public LegacyCatalogController(CatalogService catalog){this.catalog=catalog;}
    @GetMapping("/home-page/agent-square/get-bot-type-list")
    public LegacyResult<List<JSONObject>> types(@RequestHeader(value="Accept-Language",defaultValue="zh")String language){return LegacyResult.success(catalog.types(language));}
    @GetMapping("/home-page/agent-square/get-bot-page-by-type")
    public LegacyResult<JSONObject> square(@RequestParam(required=false)Integer type,@RequestParam(required=false)String search,@RequestParam(defaultValue="20")int pageSize,@RequestParam(defaultValue="1")int page){return LegacyResult.success(catalog.page(type,search,page,pageSize,false));}
    @PostMapping("/bot/page")
    public LegacyResult<JSONObject> page(@RequestBody JSONObject body){return LegacyResult.success(catalog.page(body.getInteger("botType"),body.getString("searchValue"),body.getIntValue("pageIndex",1),body.getIntValue("pageSize",15),false));}
    @GetMapping("/bot/detail/{botId}")
    public LegacyResult<JSONObject> detail(@PathVariable long botId){return LegacyResult.success(catalog.detail(botId));}
    @PostMapping("/bot/favorite/list")
    public LegacyResult<JSONObject> favorites(@RequestBody JSONObject body){return LegacyResult.success(catalog.favorites(body));}
    @PostMapping("/bot/favorite/create")
    public LegacyResult<Void> favorite(@RequestParam long botId){catalog.favorite(botId,true);return LegacyResult.success(null);}
    @PostMapping("/bot/favorite/delete")
    public LegacyResult<Void> unfavorite(@RequestParam long botId){catalog.favorite(botId,false);return LegacyResult.success(null);}
    @PostMapping("/bot/copy-bot")
    public LegacyResult<Void> copy(@RequestParam long botId,@RequestHeader(value="space-id",required=false)String space){catalog.copy(botId,space,null);return LegacyResult.success(null);}
}
