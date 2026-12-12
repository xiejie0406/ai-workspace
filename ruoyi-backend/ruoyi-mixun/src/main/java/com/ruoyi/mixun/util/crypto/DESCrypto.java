package com.ruoyi.mixun.util.crypto;
import com.ruoyi.mixun.security.Crypto;
/** 不保留原固定DES密钥；该旧传输协议已停用。 */
public class DESCrypto implements Crypto {
 public byte[] encrypt(byte[] data){throw new UnsupportedOperationException("旧DES协议已停用");}
 public byte[] decrypt(byte[] data){throw new UnsupportedOperationException("旧DES协议已停用");}
}
