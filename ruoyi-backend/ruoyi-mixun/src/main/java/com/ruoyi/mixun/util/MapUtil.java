package com.ruoyi.mixun.util;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

public class MapUtil {

    /**
     * 计算两个经纬度之间的距离（单位：米）
     *
     * @param lat1 第一个点的纬度
     * @param lng1 第一个点的经度
     * @param lat2 第二个点的纬度
     * @param lng2 第二个点的经度
     * @return 距离（单位：米）
     */
    public static double getDistance(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371; // 地球半径（单位：km）
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c * 1000;
    }


    /**
     * 根据经纬度获取省，市，区
     * @param log
     * @param lat
     */
    public static Map<String,String> getCity(String log, String lat) {
        // lat 31.2990170   纬度
        //log 121.3466440    经度
        String add = getAdd(log, lat);
        JSONObject jsonObject = JSONObject.parseObject(add);
        JSONArray jsonArray = JSONArray.parseArray(jsonObject.getString("addrList"));
        JSONObject j_2 = (JSONObject)jsonArray.get(0);
        String allAdd = j_2.getString("admName");
        String arr[] = allAdd.split(",");
        System.out.println("省:"+arr[0]+"\n市:"+arr[1]+"\n区:"+arr[2]);
        Map<String,String> map = new HashMap<>();
        map.put("province",arr[0]);
        map.put("city",arr[1]);
        map.put("county",arr[2]);
        return map;
    }


    /**
     * 根据地址获取经度和纬度
     * @param addr
     * @return
     */
    public static Map<String, BigDecimal> getLatAndLngByAddress(String addr){

        String address = "";
        String lat = "";
        String lng = "";
        try {
            address = java.net.URLEncoder.encode(addr,"UTF-8");
        } catch (Exception e) {
            System.out.println("【地址转码】地址转码错误,address="+address);
            throw new RuntimeException("【地址转码】地址转码错误,address="+address);
        }
        String url = "http://api.map.baidu.com/geocoder/v2/?address="+address+"&output=json&ak=keqEgK2e5fMflZr67mXhDiEuXvRbjAZn&callback=showLocation";
        URL myURL ;
        URLConnection httpsConn;
        try {
            myURL = new URL(url);
        } catch (Exception e) {
            System.out.println("【请求地址带参数转码】请求地址带参数转码错误");
            throw new RuntimeException("【请求地址带参数转码】请求地址带参数转码错误");
        }

        InputStreamReader insr = null;
        try {
            httpsConn = myURL.openConnection();
            if (httpsConn != null) {
                insr = new InputStreamReader(httpsConn.getInputStream(), "UTF-8");
                BufferedReader br = new BufferedReader(insr);
                String data = null;
                if ((data = br.readLine()) != null) {
                    System.out.println("map_res:"+ URLEncoder.encode(data));
                    try {
                        lat = data.substring(data.indexOf("lat") + "lat".length()+2, data.indexOf("},\"precise\""));
                        lng = data.substring(data.indexOf("lng") + "lng".length()+2, data.indexOf(",\"lat\""));
                    }catch (Exception e){
                        throw new RuntimeException("经纬度转换错误，请检查您的地址是否有误");
                    }
                }

            }
        } catch (IOException e) {
            System.out.println("【请求失败】请求失败，无法与百度地图取得联系");
            throw new RuntimeException("【请求失败】请求失败，无法与百度地图取得联系");
        }finally {
            if(insr != null){
                try {
                    insr.close();
                } catch (IOException e) {
                    throw new RuntimeException("【请求失败】请求失败，无法与百度地图取得联系");
                }
            }
        }
        Map<String, BigDecimal> map = new HashMap();
        map.put("lat", new BigDecimal(lat));
        map.put("log", new BigDecimal(lng));
        return map;
    }

    /**
     * 根据经纬度获取地区信息
     * @param log
     * @param lat
     * @return
     */
    public static String getAdd(String log, String lat ){
        //lat 小  log  大
        //参数解释: 纬度,经度 type 001 (100代表道路，010代表POI，001代表门址，111可以同时显示前三项)
        String urlString = "http://gc.ditu.aliyun.com/regeocoding?l="+lat+","+log+"&type=010";
        String res = "";
        try {
            URL url = new URL(urlString);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection)url.openConnection();
            conn.setDoOutput(true);
            conn.setRequestMethod("POST");
            java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(conn.getInputStream(),"UTF-8"));
            String line;
            while ((line = in.readLine()) != null) {
                res += line+"\n";
            }
            in.close();
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
        System.out.println(res);
        return res;
    }

}
