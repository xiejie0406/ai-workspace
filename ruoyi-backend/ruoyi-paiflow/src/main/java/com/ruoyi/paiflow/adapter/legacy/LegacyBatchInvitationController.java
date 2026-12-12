package com.ruoyi.paiflow.adapter.legacy;

import com.ruoyi.paiflow.service.BatchInvitationSearchService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/paiflow/legacy/invite-record")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyBatchInvitationController {
    private final BatchInvitationSearchService batches;
    public LegacyBatchInvitationController(BatchInvitationSearchService batches) { this.batches=batches; }
    @PostMapping("/enterprise-batch-search-username")
    public LegacyResult<BatchInvitationSearchService.Result> usernames(@RequestHeader("enterprise-id") long team,@RequestParam MultipartFile file) {return LegacyResult.success(batches.search(team,file,false));}
    @PostMapping("/enterprise-batch-search-user")
    public LegacyResult<BatchInvitationSearchService.Result> mobiles(@RequestHeader("enterprise-id") long team,@RequestParam MultipartFile file) {return LegacyResult.success(batches.search(team,file,true));}
    @GetMapping("/batch-results/{id}")
    public ResponseEntity<byte[]> result(@PathVariable String id) { return ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Type","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").header("Content-Disposition","attachment; filename=invitation-results.xlsx").body(batches.download(id)); }
}
