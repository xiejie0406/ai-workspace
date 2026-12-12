package com.ruoyi.mixun.integration;

import java.lang.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 密询业务只在显式开启时注册，默认不改变其他项目容器。 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ConditionalOnProperty(prefix="mixun", name="enabled", havingValue="true")
public @interface MixunEnabled {}
