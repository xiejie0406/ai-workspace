package com.ruoyi.mixun.util.crypto;
import com.ruoyi.mixun.security.Crypto;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
/** 业务数据兼容加密密钥由环境提供，传输不再使用旧固定AES协议。 */
public class AESCrypto implements Crypto {
 public byte[] encrypt(byte[] data){return apply(Cipher.ENCRYPT_MODE,data);}
 public byte[] decrypt(byte[] data){return apply(Cipher.DECRYPT_MODE,data);}
 private byte[] apply(int mode,byte[] data){String key=System.getenv("MIXUN_DATA_ENCRYPTION_KEY");if(key==null||!(key.getBytes(StandardCharsets.UTF_8).length==16||key.getBytes(StandardCharsets.UTF_8).length==24||key.getBytes(StandardCharsets.UTF_8).length==32))throw new IllegalStateException("未配置密询业务数据加密密钥");try{Cipher cipher=Cipher.getInstance("AES");cipher.init(mode,new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"AES"));return cipher.doFinal(data);}catch(Exception e){throw new IllegalStateException("业务数据加解密失败",e);}}
}
