package com.ruoyi.mixun.util;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.exceptions.ServerException;
import com.aliyuncs.geoip.model.v20200101.DescribeIpv4LocationRequest;
import com.aliyuncs.geoip.model.v20200101.DescribeIpv4LocationResponse;
import com.aliyuncs.profile.DefaultProfile;
import com.google.common.collect.Lists;
import com.google.gson.Gson;
import com.ruoyi.mixun.common.utils.ip.IpInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class IpUtil {

    private static final String REGION_ID = "cn-hangzhou";
    private static final String ACCESS_KEY_ID = "REDACTED_SOURCE_CREDENTIAL";
    private static final String SECRET = "";

    private static final String IP138_SERVER_URL = "http://api.ip138.com/ip/";
    private static final String IP138_DATA_TYPE = "jsonp";
    private static final String IP138_TOKEN = "d22e5062c51eb5e0dd0473fe8d2fb34a";

    private static IAcsClient client;

    static {
        DefaultProfile profile = DefaultProfile.getProfile(REGION_ID, ACCESS_KEY_ID, SECRET);
        client = new DefaultAcsClient(profile);
    }

    public static IpInfo getIpInfo(String ip) {

        DescribeIpv4LocationResponse response = null;
        DescribeIpv4LocationRequest request = new DescribeIpv4LocationRequest();
        request.setIp(ip);
        try {
            response = client.getAcsResponse(request);
            log.info("调用阿里 ip地址查询接口 >> ip:{}, 返回: {}", ip, new Gson().toJson(response));

        } catch (ServerException e) {
            e.printStackTrace();
        } catch (ClientException e) {
            log.error("调用阿里 ip地址查询接口异常 >> ErrCode:{}, ErrMsg: {}, RequestId:{}", e.getErrCode(), e.getErrMsg(), e.getRequestId());
        }
        if (null != response) {
            IpInfo ipInfo = new IpInfo();
            BeanUtils.copyProperties(response, ipInfo);
            return ipInfo;
        }
        return null;
    }

    public static IpInfo getIpInfoByIp138(String ip, String token) {
        IpInfo ipInfo = null;
        if (StringUtils.isBlank(token)) {
            token = IP138_TOKEN;
        }
        Map<String, Object> params = new HashMap<>();
        params.put("datatype", IP138_DATA_TYPE);
        params.put("token", token);
        params.put("ip", ip);
        String resp;
        try {
            resp = HttpKit.get(IP138_SERVER_URL, params);
            log.info("调用IP138 ip地址查询接口 >> serviceUrl:{}, params:{}, 返回: {}", IP138_SERVER_URL, params, resp);

        } catch (Exception e) {
            log.error("调用IP138 ip地址查询接口出现异常", e);
            return ipInfo;
        }
        if (StringUtils.isBlank(resp)) {
            return ipInfo;
        }
        JSONObject resultObj = JSONObject.parseObject(resp);
        if (null != resultObj && resultObj.containsKey("ret") && resultObj.getString("ret").equalsIgnoreCase("ok")) {
            JSONArray arr = resultObj.getJSONArray("data");
            ipInfo = new IpInfo();
            ipInfo.setIp(ip);
            ipInfo.setCountry(arr.getString(0));
            ipInfo.setProvince(arr.getString(1));
            ipInfo.setCity(arr.getString(2));
            ipInfo.setCounty(arr.getString(3));
            ipInfo.setIsp(arr.getString(4));
        }
        return ipInfo;
    }

    public static void main(String[] args) {
        List<String> ipList = Lists.newArrayList("221.206.131.10", "124.64.120.162", "36.128.75.7");
        ipList.forEach(ip -> {
            System.out.println(getIpInfo(ip));
        });
    }
}
