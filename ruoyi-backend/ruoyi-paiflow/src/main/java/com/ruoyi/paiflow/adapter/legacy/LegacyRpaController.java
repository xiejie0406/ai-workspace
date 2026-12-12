package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.RpaResourceService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 原 RPA 页面请求复用中心权限与空间，不暴露旧用户字段和明文 key。 */
@RestController
@RequestMapping("/paiflow/legacy/api/rpa")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyRpaController {
    private final RpaResourceService rpa;
    public LegacyRpaController(RpaResourceService rpa){this.rpa=rpa;}
    @GetMapping("/source/list") public LegacyResult<List<JSONObject>> sources(){return LegacyResult.success(rpa.sources());}
    @GetMapping("/list") public LegacyResult<List<JSONObject>> list(@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="")String name){return LegacyResult.success(rpa.list(space,name));}
    @PostMapping public LegacyResult<JSONObject> create(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(rpa.create(space,body));}
    @GetMapping("/{id}") public LegacyResult<JSONObject> detail(@RequestHeader(value="space-id",required=false)String space,@PathVariable long id,@RequestParam(defaultValue="")String name){return LegacyResult.success(rpa.detail(space,id,name));}
    @PutMapping("/{id}") public LegacyResult<JSONObject> update(@RequestHeader(value="space-id",required=false)String space,@PathVariable long id,@RequestBody JSONObject body){return LegacyResult.success(rpa.update(space,id,body));}
    @DeleteMapping("/{id}") public LegacyResult<Void> delete(@RequestHeader(value="space-id",required=false)String space,@PathVariable long id,@RequestParam Long revision){rpa.delete(space,id,revision);return LegacyResult.success(null);}
}
