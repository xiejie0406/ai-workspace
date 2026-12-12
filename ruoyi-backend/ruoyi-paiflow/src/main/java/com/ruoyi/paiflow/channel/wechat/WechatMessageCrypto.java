package com.ruoyi.paiflow.channel.wechat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;

/** 原简化包装的真实实现；复用原WXBizMsgCrypt，校验失败不返回示例授权消息。 */
public class WechatMessageCrypto {
    private final String token;
    private final WXBizMsgCrypt cipher;
    public WechatMessageCrypto(String token,String encodingAesKey,String componentAppid){
        if(token==null || token.isBlank() || componentAppid==null || componentAppid.isBlank())throw new IllegalArgumentException("微信渠道身份未配置");
        this.token=token;
        try{cipher=new WXBizMsgCrypt(token,encodingAesKey,componentAppid);}catch(AesException invalid){throw new IllegalArgumentException("微信加密配置无效");}
    }
    public String decryptMessage(String signature,String timestamp,String nonce,String encrypted){
        if(encrypted==null || encrypted.isBlank() || encrypted.length()>1024*1024 || signature==null || !signature.matches("[a-f0-9]{40}") || timestamp==null || nonce==null)throw new IllegalArgumentException("微信加密消息无效");
        try{return cipher.decryptMsg(signature,timestamp,nonce,encrypted);}catch(AesException invalid){throw new IllegalArgumentException("微信消息验签或解密失败");}
    }
    public boolean verifySignature(String signature,String timestamp,String nonce){
        if(signature==null || !signature.matches("[a-f0-9]{40}") || timestamp==null || timestamp.isBlank() || nonce==null || nonce.isBlank())return false;
        try{String[] parts={token,timestamp,nonce};Arrays.sort(parts);String expected=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(String.join("",parts).getBytes(StandardCharsets.UTF_8)));return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),signature.getBytes(StandardCharsets.US_ASCII));}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
}
