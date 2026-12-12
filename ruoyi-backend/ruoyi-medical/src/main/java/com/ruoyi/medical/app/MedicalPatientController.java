package com.ruoyi.medical.app;

import com.ruoyi.medical.legacy.system.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.web.util.UriUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** 患者端显式白名单分派；不转发任意旧后台接口。 */
@RestController
@ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@PreAuthorize("isAuthenticated()")
public class MedicalPatientController {
    private final MedicalPatientService service;
    public MedicalPatientController(MedicalPatientService service) { this.service = service; }

    @RequestMapping(value="/medical/app/{*path}", method={RequestMethod.GET,RequestMethod.POST,RequestMethod.DELETE})
    public Result<?> dispatch(HttpServletRequest request,
            @RequestBody(required=false) Map<String,Object> body) {
        String prefix = request.getContextPath() + "/medical/app";
        String path = request.getRequestURI().substring(prefix.length());
        if(path.matches("(?i).*%(2f|5c|25).*")) throw new ServiceException("接口路径编码无效",400);
        path=UriUtils.decode(path,StandardCharsets.UTF_8);
        return Result.ok(service.dispatch(request.getMethod(), path, request.getParameterMap(), body == null ? Map.of() : body));
    }
}
