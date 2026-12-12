package com.ruoyi.mixun.common.utils.bean;

/**
 * <p>
 * BEAN转换
 * </p>
 *
 * @author zhangruiqun@yuliao520.cn
 */
public interface Convert {

    /**
     * 获取自动转换后的JavaBean对象
     *
     * @param <T>         the type pojo
     * @param targetClazz the target clazz
     * @return t
     */
    default <T> T convert(Class<T> targetClazz) {
        return BeanUtil.map(this, targetClazz);
    }

    /**
     * 获取自动转换后的JavaBean对象
     *
     * @param <D>               the type pojo
     * @param destinationObject 目标对象
     */
    default <D> void convert(D destinationObject) {
        BeanUtil.map(this, destinationObject);
    }
}

