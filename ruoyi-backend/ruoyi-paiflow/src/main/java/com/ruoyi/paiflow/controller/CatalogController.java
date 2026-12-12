package com.ruoyi.paiflow.controller;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.paiflow.service.CatalogService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/catalog")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class CatalogController {
    private final CatalogService catalog;
    public CatalogController(CatalogService catalog){this.catalog=catalog;}
    @PostMapping("/preparations/{id}")
    @Log(title="PaiFlow广场公开",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult list(@PathVariable String id,@RequestParam(defaultValue="false") boolean allowCopy){return AjaxResult.success(catalog.listPrepared(id,allowCopy));}
    @PostMapping("/{id}/copy")
    @Log(title="PaiFlow广场复制",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult copy(@PathVariable long id,@RequestHeader(value="space-id",required=false)String space,@RequestParam(required=false)String name){return AjaxResult.success(catalog.copy(id,space,name));}
    @DeleteMapping("/{id}")
    @Log(title="PaiFlow广场下架",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult withdraw(@PathVariable long id,@RequestParam long revision){catalog.withdraw(id,revision);return AjaxResult.success();}
}
