package com.ruoyi.mixun.util.baidu;

import com.baidu.aip.contentcensor.AipContentCensor;
import com.baidu.aip.contentcensor.EImgType;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.util.baidu.BaiduAuditUtil")
public class BaiduAuditUtil {

    @Autowired(required=false)
    @org.springframework.beans.factory.annotation.Qualifier("com.ruoyi.mixun.util.baidu.baiduAudit")
    AipContentCensor baiduAudit;

    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.baidu-audit-enabled:false}")
    private boolean auditEnabled;

    private void requireEnabled() {
        if (!auditEnabled || baiduAudit == null) throw new com.ruoyi.mixun.exception.CustomException("第三方内容审核暂未启用");
    }

    public CheckResult textCheck(String text) {
        requireEnabled();
        JSONObject jsonObject = baiduAudit.textCensorUserDefined(text);
        log.info("BaiduAuditUtil.textCheck result={}", jsonObject);
        int conclusionType = jsonObject.getInt("conclusionType");
        CheckResult checkResult = new CheckResult();
        if (conclusionType == 1) {
            checkResult.setIsPass(true);
        } else {
            checkResult.setIsPass(false);
            JSONArray jsonArray = jsonObject.getJSONArray("data");
            JSONObject object = (JSONObject)jsonArray.get(0);
            checkResult.setMsg(object.getString("msg"));
        }
        return checkResult;
    }

    public CheckResult textImg(String url) {
        requireEnabled();
        JSONObject jsonObject = baiduAudit.imageCensorUserDefined(url, EImgType.URL, null);
        log.info("BaiduAuditUtil.textImg result={}", jsonObject);
        int conclusionType = jsonObject.getInt("conclusionType");
        CheckResult checkResult = new CheckResult();
        if (conclusionType == 1) {
            checkResult.setIsPass(true);
        } else {
            checkResult.setIsPass(false);
            JSONArray jsonArray = jsonObject.getJSONArray("data");
            JSONObject object = (JSONObject)jsonArray.get(0);
//            log.info("jsonArray:{} object:{}", jsonArray, object);
            checkResult.setMsg(object.getString("msg"));
        }
        return checkResult;
    }


}
