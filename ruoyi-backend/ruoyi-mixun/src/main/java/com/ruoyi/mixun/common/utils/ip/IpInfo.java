package com.ruoyi.mixun.common.utils.ip;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;

@Data
public class IpInfo {

    private String ip;
    private String country;
    private String province;
    private String city;
    private String area;
    private String isp;
    private String postcode;
    private String teleAreaCode;
    private String county;


    public static IpInfo buildByIpLocationStr(String ipStr){
        IpInfo ipInfo = new IpInfo();
        if (StringUtils.isBlank(ipStr)){
            return ipInfo;
        }
        String[] split = ipStr.split("\t");

        if (split.length < 7){
            return ipInfo;
        }
        ipInfo.country = split[0];
        ipInfo.province = split[1];
        ipInfo.city = split[2];
        ipInfo.area = split[3];
        ipInfo.isp = split[4];
        ipInfo.postcode = split[5];
        ipInfo.teleAreaCode = split[6];
        return ipInfo;
    }
}
