package com.ruoyi.mixun.util.crypto;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

public class MD5Util {

    public static String digest(String data) {
        return digest(data.getBytes(StandardCharsets.UTF_8));
    }

    public static String digest(byte[] data) {
        return DigestUtils.md5DigestAsHex(data);
    }

}
