package com.ruoyi.mixun.util;

import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.config.SpringContentComponent;
import lombok.Getter;

/**
 * @Description: com.shenqi.playletappcommon.util
 * @Date: 2022/9/16 15:39
 */
@Getter
public class UrlComponentUtil {

    private static final String HTTPS_PREFIX = "https://";
    private static final String HTTP_PREFIX = "http://";

    private UrlComponentUtil() {
    }

    public static String componentImgUrl(String url) {
        if (url.startsWith(HTTPS_PREFIX) || url.startsWith(HTTP_PREFIX)) {
            return url;
        }
        OssProperties bean = SpringContentComponent.getBean(OssProperties.class);
        String domainName = bean.getImgDomain();
        String firstStr = url.substring(0, 1);
        if (!"/".equals(firstStr)) {
            url = "/" + url;
        }
        url = domainName + url;
        if (url.startsWith(HTTPS_PREFIX) || url.startsWith(HTTP_PREFIX)) {
            return url;
        }
        return HTTPS_PREFIX + url;
    }

//    public static String componentVideoUrl(String url) {
//        if (url.startsWith(HTTPS_PREFIX)) {
//            return url;
//        }
//        OssProperties bean = SpringContentComponent.getBean(OssProperties.class);
//        String domainName = bean.getVideoBindDomain();
//        String firstStr = url.substring(0, 1);
//        if (!"/".equals(firstStr)) {
//            url = "/" + url;
//        }
//        url = domainName + url;
//        if (url.startsWith(HTTPS_PREFIX) || url.startsWith(HTTP_PREFIX)) {
//            return url;
//        }
//        return HTTPS_PREFIX + url;
//    }
//    public static String componentVideoUrl(String url, String domain) {
//        if (url.startsWith(HTTPS_PREFIX)|| url.startsWith(HTTP_PREFIX)) {
//            return url;
//        }
//        if(StringUtils.isBlank(domain)) {
//            OssProperties bean = SpringContentComponent.getBean(OssProperties.class);
//            domain = bean.getVideoBindDomain();
//        }
//        String firstStr = url.substring(0, 1);
//        if (!"/".equals(firstStr)) {
//            url = "/" + url;
//        }
//         url = domain + url;
//        if (url.startsWith(HTTPS_PREFIX) || url.startsWith(HTTP_PREFIX)) {
//            return url;
//        }
//        return HTTP_PREFIX + url;
//    }
}
