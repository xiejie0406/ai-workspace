package com.ruoyi.mixun.config;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 *
 * @Description: com.shenqi.playletappcommon.config
 * @Date: 2022/9/16 15:43
 */

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.config.SpringContentComponent")
public class SpringContentComponent implements ApplicationContextAware {

    public static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        SpringContentComponent.applicationContext = applicationContext;
    }

    public static ApplicationContext getApplicationContext() {
        return SpringContentComponent.applicationContext;
    }

    public static Object getBean(String name) {
        return getApplicationContext().getBean(name);
    }

    public static <T> T getBean(Class<T> clazz) {
        return getApplicationContext().getBean(clazz);
    }

    public static <T> T getBean(String name, Class<T> clazz) {
        return getApplicationContext().getBean(name, clazz);
    }
}
