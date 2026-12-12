package com.ruoyi.mixun.security;

import org.springframework.core.MethodParameter;

public class NeedCrypto {

    static boolean needEncrypt(MethodParameter methodParameter) {
        boolean encrypt = false;
        boolean classAnnotationPresented =
                methodParameter.getContainingClass().isAnnotationPresent(EncryptResponse.class);
        boolean methodAnnotationPresented = methodParameter.getMethod().isAnnotationPresent(EncryptResponse.class);

        if (classAnnotationPresented) {
            //类上标注的是否需要加密
            encrypt = methodParameter.getContainingClass().getAnnotation(EncryptResponse.class).value();
            //类不加密，所有都不加密
            if (!encrypt) {
                return false;
            }
        }

        if (methodAnnotationPresented) {
            //方法上标注的是否需要加密
            encrypt = methodParameter.getMethod().getAnnotation(EncryptResponse.class).value();
        }

        return encrypt;
    }

    static boolean needDecrypt(MethodParameter methodParameter) {
        boolean decrypt = false;
        boolean classAnnotationPresented = methodParameter.getContainingClass().isAnnotationPresent(DecryptRequest.class);
        boolean methodAnnotationPresented = methodParameter.getMethod().isAnnotationPresent(DecryptRequest.class);

        if (classAnnotationPresented) {
            //类上标注的是否需要解密
            decrypt = methodParameter.getContainingClass().getAnnotation(DecryptRequest.class).value();
            //类不加密，所有都不加密
            if (!decrypt) {
                return false;
            }
        }
        if (methodAnnotationPresented) {
            //方法上标注的是否需要解密
            decrypt = methodParameter.getMethod().getAnnotation(DecryptRequest.class).value();
        }
        return decrypt;
    }

}
