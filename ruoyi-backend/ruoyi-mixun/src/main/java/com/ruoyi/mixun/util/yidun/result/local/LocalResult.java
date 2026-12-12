package com.ruoyi.mixun.util.yidun.result.local;

import cn.hutool.core.collection.CollectionUtil;
import com.ruoyi.mixun.constant.VerifyInfoType;
import com.ruoyi.mixun.util.yidun.result.image.Label;
import com.ruoyi.mixun.util.yidun.result.image.Level;
import com.ruoyi.mixun.util.yidun.result.image.Result;
import com.ruoyi.mixun.util.yidun.result.image.YDImageResult;
import com.ruoyi.mixun.util.yidun.result.text.YDTextResult;
import org.apache.commons.lang3.StringUtils;

import java.util.*;

/**
 * 封装成统一的
 */
public class LocalResult {
    public VerifyInfoType verifyType;
    public Map<String, String> spams;
    public Map<String, String> suspects;
    public Map<String, String> all;

    public LocalResult(VerifyInfoType verifyType, YDImageResult results) {
        this.verifyType = verifyType;
        spams = flatMapByLevel(results.getResult(), Level.CONFIRM);
        suspects = flatMapByLevel(results.getResult(), Level.SUSPECTED);
        all = new HashMap<>();
        all.putAll(spams);
        all.putAll(suspects);
    }

    public LocalResult(VerifyInfoType verifyType, YDTextResult results) {
        this.verifyType = verifyType;
        if (results.getResult().getAction() == 0) {
            spams = Collections.emptyMap();
            suspects = Collections.emptyMap();
        } else if (results.getResult().getAction() == 1) {
            suspects = flatTextMap(results.getResult());
            spams = Collections.emptyMap();
        } else {
            suspects = Collections.emptyMap();
            spams = flatTextMap(results.getResult());
        }
        all = new HashMap<>();
        all.putAll(spams);
        all.putAll(suspects);
    }

    /**
     * 是否存在嫌疑结果（机器审核判定为有嫌疑，需要人工审核）
     *
     * @return
     */
    public boolean hasSuspect() {
        return CollectionUtil.isNotEmpty(suspects);
    }

    /**
     * 是否存在垃圾结果（机器审核不通过）
     *
     * @return
     */
    public boolean hasSpam() {
        return CollectionUtil.isNotEmpty(spams);
    }

    private Map<String, String> flatMapByLevel(List<Result> results, Integer level) {
        if (CollectionUtil.isEmpty(results) || Objects.isNull(level)) {
            return Collections.emptyMap();
        }

        Map<String, String> map = new HashMap<>(results.size());
        Iterator<Result> iterator = results.iterator();
        while (iterator.hasNext()){
            Result result = iterator.next();
            String findLabel = null;
            for (Label label : result.getLabels()) {
                if (level.equals(label.getLevel())) {
                    findLabel = YDImageResult.labelMap.get(label.getLabel());
                    break;
                }
            }
            if (StringUtils.isNotBlank(findLabel)) {
                map.put(result.getName(), findLabel);
                iterator.remove();
            }
        }
        return map;
    }

    private Map<String, String> flatTextMap(com.ruoyi.mixun.util.yidun.result.text.Result result) {
        if (Objects.isNull(result)) {
            return Collections.emptyMap();
        }

        Map<String, String> map = new HashMap<>(1);
        StringBuffer findLabel = new StringBuffer();
        for (com.ruoyi.mixun.util.yidun.result.text.Label label : result.getLabels()) {
            String str = YDTextResult.labelMap.get(label.getLabel());
            findLabel.append(str)
                    .append(":")
                    .append(StringUtils.join(label.getDetails().getHint(), ","));
        }

        map.put(result.getTaskId(), findLabel.toString());
        return map;
    }
}
