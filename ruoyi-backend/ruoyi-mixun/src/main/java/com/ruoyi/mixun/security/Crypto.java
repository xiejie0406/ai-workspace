package com.ruoyi.mixun.security;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 用于请求参数加解密接口声明，可以实现各种加解密实现类
 */
public interface Crypto {

    byte[] encrypt(byte[] src);

    byte[] decrypt(byte[] src);

    default String encrypt(String src) {
        return encrypt(src, StandardCharsets.UTF_8);
    }

    default String decrypt(String src) {
        return decrypt(src, StandardCharsets.UTF_8);
    }

    default String encrypt(String src, Charset charset) {
        byte[] data = encrypt(src.getBytes(charset));
        // return HexUtil.bytesToHexString(data);
        return Base64.getEncoder().encodeToString(data);
    }

    default String decrypt(String src, Charset charset) {
//        byte[] data = decrypt(HexUtil.hexStringToBytes(src));
        byte[] data = decrypt(Base64.getDecoder().decode(src));
        return new String(data, charset);
    }

}
