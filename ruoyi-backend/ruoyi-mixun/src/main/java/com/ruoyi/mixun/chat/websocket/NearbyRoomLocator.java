package com.ruoyi.mixun.chat.websocket;

/** 与附近房间经纬度换算接口共享同一算法，不能信任客户端的收费标志。 */
@FunctionalInterface
public interface NearbyRoomLocator {
    long roomId(double latitude, double longitude);
}
