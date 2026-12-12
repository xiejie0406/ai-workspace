package com.ruoyi.paiflow.adapter.legacy;
import com.ruoyi.paiflow.service.LegacyCommercialMetadataService;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
@RestController @RequestMapping("/paiflow/legacy") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyCommercialMetadataController {
 private final LegacyCommercialMetadataService service;public LegacyCommercialMetadataController(LegacyCommercialMetadataService service){this.service=service;}
 @GetMapping("/userAuth/getOrder")public LegacyResult<?> orders(@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="50")int pageSize){return LegacyResult.success(service.orders(space,page,pageSize));}
 @GetMapping("/userAuth/getOrderMeta")public LegacyResult<?> personal(@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(service.metadata(space,false));}
 @GetMapping("/userAuth/getTeamOrderMeta")public LegacyResult<?> team(@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(service.metadata(space,true));}
 @GetMapping("/user/profile/specialUser")public LegacyResult<?> special(@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(service.special(space));}
}
