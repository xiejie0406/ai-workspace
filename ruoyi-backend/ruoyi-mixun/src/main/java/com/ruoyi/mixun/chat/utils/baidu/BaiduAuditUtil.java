package com.ruoyi.mixun.chat.utils.baidu;

import com.baidu.aip.contentcensor.AipContentCensor;
import com.baidu.aip.contentcensor.EImgType;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="mixun.integrations", name="baidu-audit-enabled", havingValue="true")
@Component("com.ruoyi.mixun.chat.utils.baidu.BaiduAuditUtil")
public class BaiduAuditUtil {

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("com.ruoyi.mixun.chat.utils.baidu.baiduAudit")
    AipContentCensor baiduAudit;

    public CheckResult textCheck(String text) {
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
