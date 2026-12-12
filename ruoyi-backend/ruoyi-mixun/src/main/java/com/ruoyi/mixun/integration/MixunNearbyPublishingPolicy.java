package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.util.baidu.BaiduAuditUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Map;

/** 仅用于说说与评论；本地直接发布是独立模式，不代表供应商审核通过。 */
@MixunEnabled
@Component
public class MixunNearbyPublishingPolicy {
    public static final String LOCAL_NOTICE = "本地直接发布，未接入内容审核";
    private final BaiduAuditUtil supplier;
    @Value("${mixun.content.nearby-publish-mode:SUPPLIER}")
    private String mode = "SUPPLIER";
    @Value("${mixun.integrations.baidu-audit-enabled:false}")
    private boolean supplierEnabled;

    public MixunNearbyPublishingPolicy(BaiduAuditUtil supplier) { this.supplier = supplier; }

    private boolean localDirect() {
        if ("LOCAL_DIRECT".equals(mode)) return true;
        if ("SUPPLIER".equals(mode)) return false;
        throw new IllegalStateException("说说发布模式配置无效");
    }

    /** 非空返回拒绝原因；本地分支不构造审核通过结果、不调用供应商。 */
    public String rejectionReason(String text, String imageUrls) {
        if (text == null || text.isBlank()) throw new com.ruoyi.mixun.exception.CustomException("内容不能为空");
        if (localDirect()) return null;
        var textResult = supplier.textCheck(text);
        if (!Boolean.TRUE.equals(textResult.getIsPass())) return textResult.getMsg() == null ? "内容未通过审核" : textResult.getMsg();
        if (imageUrls != null) {
            for (String url : imageUrls.split(",")) {
                if (!url.isBlank()) {
                    var imageResult = supplier.textImg(url);
                    if (!Boolean.TRUE.equals(imageResult.getIsPass())) return imageResult.getMsg() == null ? "图片未通过审核" : imageResult.getMsg();
                }
            }
        }
        return null;
    }

    public Map<String, Object> describe() {
        boolean local = localDirect();
        return Map.of("mode", mode, "automaticAudit", !local && supplierEnabled,
                "notice", local ? LOCAL_NOTICE : supplierEnabled ? "发布内容需经过供应商审核" : "第三方内容审核暂未启用");
    }

    public Result<Void> success() {
        return localDirect() ? Result.success(0, LOCAL_NOTICE, null) : Result.success();
    }
}
