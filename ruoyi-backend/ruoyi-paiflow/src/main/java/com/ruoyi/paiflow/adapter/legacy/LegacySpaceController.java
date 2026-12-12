package com.ruoyi.paiflow.adapter.legacy;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.paiflow.service.SpaceService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/paiflow/legacy/space")
@ConditionalOnProperty(prefix = "paiflow", name = "enabled", havingValue = "true")
public class LegacySpaceController {
    private final SpaceService spaces;
    private com.ruoyi.paiflow.service.UserProfileService profiles;
    @org.springframework.beans.factory.annotation.Autowired
    public void useProfiles(com.ruoyi.paiflow.service.UserProfileService profiles) { this.profiles=profiles; }
    public LegacySpaceController(SpaceService spaces) { this.spaces = spaces; }
    public record Create(String name, String description, String avatarUrl) {}
    public record Update(long id, String name, String description, String avatarUrl, Long revision) {}
    @PostMapping("/oss-version-user-upgrade")
    @Log(title="PaiFlow版本偏好",businessType=BusinessType.UPDATE)
    public LegacyResult<Boolean> chooseEdition() { return LegacyResult.success(profiles.chooseEnterpriseEdition()); }
    @PostMapping("/create-corporate-space")
    @Log(title="PaiFlow团队空间",businessType=BusinessType.INSERT)
    public LegacyResult<Long> createCorporate(@RequestHeader("enterprise-id") long teamId,@RequestBody Create body) { return LegacyResult.success(spaces.createCorporate(teamId,body.name(),body.description(),body.avatarUrl())); }
    @PostMapping("/update-corporate-space")
    @Log(title="PaiFlow团队空间",businessType=BusinessType.UPDATE)
    public LegacyResult<String> updateCorporate(@RequestHeader("enterprise-id") long teamId,@RequestBody Update body) { spaces.updateCorporate(teamId,body.id(),body.name(),body.description(),body.avatarUrl(),body.revision());return LegacyResult.success("更新成功"); }
    @GetMapping("/corporate-list")
    public LegacyResult<List<SpaceService.Summary>> corporate(@RequestHeader("enterprise-id") long teamId,@RequestParam(required=false) String name) { return LegacyResult.success(spaces.listCorporate(teamId,name,false)); }
    @GetMapping("/corporate-join-list")
    public LegacyResult<List<SpaceService.Summary>> joinedCorporate(@RequestHeader("enterprise-id") long teamId,@RequestParam(required=false) String name) { return LegacyResult.success(spaces.listCorporate(teamId,name,true)); }
    @GetMapping("/corporate-count")
    public LegacyResult<SpaceService.CorporateCount> corporateCount(@RequestHeader("enterprise-id") long teamId) { return LegacyResult.success(spaces.corporateCount(teamId)); }
    @PostMapping("/create-personal-space")
    @Log(title = "PaiFlow个人空间", businessType = BusinessType.INSERT)
    public LegacyResult<Long> create(@RequestBody Create body) {
        return LegacyResult.success(spaces.createPersonal(body.name(),body.description(),body.avatarUrl()));
    }
    @PostMapping("/update-personal-space")
    @Log(title = "PaiFlow个人空间", businessType = BusinessType.UPDATE)
    public LegacyResult<String> update(@RequestBody Update body) {
        spaces.updatePersonal(body.id(),body.name(),body.description(),body.avatarUrl(),body.revision());
        return LegacyResult.success("更新成功");
    }
    @GetMapping("/personal-list")
    public LegacyResult<List<SpaceService.Summary>> list(@RequestParam(required=false) String name) { return LegacyResult.success(spaces.listPersonal(name,false)); }
    @GetMapping("/personal-self-list")
    public LegacyResult<List<SpaceService.Summary>> owned(@RequestParam(required=false) String name) { return LegacyResult.success(spaces.listPersonal(name,true)); }
    @GetMapping("/check-name")
    public LegacyResult<Boolean> checkName(@RequestParam String name,@RequestParam(required=false) Long id) { return LegacyResult.success(spaces.checkName(name,id)); }
    @GetMapping("/detail")
    public LegacyResult<SpaceService.Summary> detail(@RequestHeader("space-id") long id) { return LegacyResult.success(spaces.detail(id)); }
    @GetMapping("/visit-space")
    public LegacyResult<SpaceService.Summary> visit(@RequestParam(required=false) Long spaceId) { return LegacyResult.success(spaces.visit(spaceId)); }
    @GetMapping("/recent-visit-list")
    public LegacyResult<List<SpaceService.Summary>> recent() { return LegacyResult.success(spaces.recent()); }
    @GetMapping("/get-last-visit-space")
    public LegacyResult<SpaceService.Summary> last() { return LegacyResult.success(spaces.last()); }
}
