package com.ruoyi.mixun.common;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.mixun.common.utils.ip.IpUtils;
import com.ruoyi.mixun.security.Crypto;
import com.ruoyi.mixun.util.crypto.AESCrypto;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.springframework.web.bind.annotation.RequestHeader;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;

import static com.ruoyi.mixun.util.TokenUtil.*;


public abstract class BaseApi {

    protected Crypto crypto;

    public BaseApi() {
        crypto = new AESCrypto();
    }

    protected String getToken(@RequestHeader Map<String, String> headers) {
        String auth = headers.getOrDefault("authorization", headers.getOrDefault("Authorization", ""));
        String token = auth.startsWith("Bearer ") ? auth.substring(7) : headers.get(HTTP_HEADER_TOKEN_KEY.toLowerCase());
        Validate.notBlank(token, "请先登录");
        return token;
    }

    protected String getH5Token(@RequestHeader Map<String, String> headers) {
        return getToken(headers);
    }

    /**
     * 获取版本号，如：1.1.1
     *
     * @param headers
     * @return
     */
    protected String getVersion(@RequestHeader Map<String, String> headers) {
        CommonParam commonParam = getCommonParam(headers);
        if (commonParam != null) {
            return commonParam.getVer();
        }
        return null;
    }

    /**
     * 只有大于版本1.2.3.1时候需要解密
     * 解密文
     *
     * @return
     */
    protected String decrypt(String ciphertext, Map<String, String> headers) {
        return ciphertext;
    }

    protected String getAppSign(@RequestHeader Map<String, String> headers) {
        return headers.getOrDefault("X-App-Sign".toLowerCase(), "");
    }

    /**
     * 从公参里面获取设备id
     * @param headers
     * @return
     */
    protected String getDeviceId(@RequestHeader Map<String, String> headers) {
        String deviceId = getCommonParam(headers).getDeviceId();
        Validate.notBlank(deviceId, "设备id为空");
        return deviceId;
    }

    protected CommonParam getCommonParam(@RequestHeader Map<String, String> headers) {
        String raw = headers == null ? null : headers.get(HTTP_HEADER_COMMON_INFO.toLowerCase());
        CommonParam result = StringUtils.isBlank(raw) ? new CommonParam() : JSON.parseObject(raw, CommonParam.class);
        if (result == null) result = new CommonParam();
        if (result.getPlatType() == null) result.setPlatType(1);
        if (result.getOs() == null) result.setOs(1);
        if (result.getVer() == null) result.setVer("1.0.0");
        if (result.getCh() == null) result.setCh("local");
        if (result.getDeviceId() == null) result.setDeviceId("mixun-local");
        if (result.getDeviceType() == null) result.setDeviceType("1");
        result.setIp(IpUtils.getIpAddr(ServletUtils.getRequest()));
        return result;
    }


    @ApiModel
    public static class IdParam {
        @NotNull(message = "主键ID不能为空")
        @ApiModelProperty("id")
        private Long id;

        public IdParam() {
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }
    }

    @ApiModel
    public static class UidParam {
        @ApiModelProperty("用户uid")
        private Long uid;

        public UidParam() {
        }

        public Long getUid() {
            return uid;
        }

        public void setUid(Long uid) {
            this.uid = uid;
        }
    }

    @ApiModel
    public static class UidStrParam {
        @ApiModelProperty("用户uid，字符串格式")
        private String uid;

        public UidStrParam() {

        }

        public String getUid() {
            return uid;
        }

        public void setUid(String uid) {
            this.uid = uid;
        }
    }

    @ApiModel
    public static class SourceParam {
        @ApiModelProperty("入口：u_center用户中心、videoRenew通话续费、home_hq看优质跳充值")
        private String source;

        public String getSource() {
            return source;
        }

        public void setSource(String source) {
            this.source = source;
        }
    }

    @ApiModel
    public static class PageParam {
        @ApiModelProperty("分页参数：页码")
        private Integer page;
        @ApiModelProperty("分页参数：每页记录数")
        private Integer size;
        @ApiModelProperty("分页参数：上一次获取数据的最小id")
        private Long minId;
        @ApiModelProperty("分页参数：上一次获取数据的最大id")
        private Long maxId;


        // 页码下限
        private static final Integer PAGE_MIN_THRESHOLD = 1;
        // 每页记录数下限
        private static final Integer SIZE_MIN_THRESHOLD = 1;
        // 每页记录数上限
        private static final Integer SIZE_MAX_THRESHOLD = 20;
        // 最小、最大ID限制
        private static final Long MIN_ID_THRESHOLD = 0L;
        private static final Long MAX_ID_THRESHOLD = 0L;

        public PageParam() {

        }

        public Integer getPage() {
            if (page == null || page < PAGE_MIN_THRESHOLD) {
                page = PAGE_MIN_THRESHOLD;
            }
            return page;
        }

        public void setPage(Integer page) {
            this.page = page;
        }

        public Integer getSize() {
            if (size == null || size < SIZE_MIN_THRESHOLD || size > SIZE_MAX_THRESHOLD) {
                size = SIZE_MAX_THRESHOLD;
            }
            return size;
        }

        public void setSize(Integer size) {
            this.size = size;
        }

        public Long getMinId() {
            if (minId == null || minId < MIN_ID_THRESHOLD) {
                minId = MIN_ID_THRESHOLD;
            }
            return minId;
        }

        public void setMinId(Long minId) {
            this.minId = minId;
        }

        public Long getMaxId() {
            if (maxId == null || maxId < MAX_ID_THRESHOLD) {
                maxId = MAX_ID_THRESHOLD;
            }
            return maxId;
        }

        public void setMaxId(Long maxId) {
            this.maxId = maxId;
        }
    }


    @ApiModel
    public static class StatusParam {
        @ApiModelProperty("status")
        private Integer status;

        public StatusParam() {
        }

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }
    }

}
