package com.ruoyi.mixun.security;

import org.springframework.core.MethodParameter;

/**
 * 响应体是否需要压缩，类或者方法上面注解CompressResponse
 */
public class NeedCompress {

    static boolean needCompress(MethodParameter methodParameter) {
        boolean compress = false;
        boolean classAnnotationPresented =
                methodParameter.getContainingClass().isAnnotationPresent(CompressResponse.class);
        boolean methodAnnotationPresented = methodParameter.getMethod().isAnnotationPresent(CompressResponse.class);

        if (classAnnotationPresented) {
            //类上标注的是否需要压缩
            compress = methodParameter.getContainingClass().getAnnotation(CompressResponse.class).value();
            //类不压缩，所有都不压缩
            if (!compress) {
                return false;
            }
        }

        if (methodAnnotationPresented) {
            //方法上标注的是否需要压缩
            compress = methodParameter.getMethod().getAnnotation(CompressResponse.class).value();
        }

        return compress;
    }

}
