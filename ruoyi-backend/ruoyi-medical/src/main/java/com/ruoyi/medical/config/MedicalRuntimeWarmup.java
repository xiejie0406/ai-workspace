package com.ruoyi.medical.config;

import com.ruoyi.common.utils.http.UserAgentUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** 医疗通道在接收登录前预热共享解析器，不让首位登录者承担规则装载耗时。 */
@Component
@Lazy(false)
@ConditionalOnProperty(prefix="medical",name="enabled",havingValue="true")
public class MedicalRuntimeWarmup implements InitializingBean {
    private static final Logger LOG=LoggerFactory.getLogger(MedicalRuntimeWarmup.class);
    private final Runnable initializer;

    public MedicalRuntimeWarmup() {
        this(()->{
            String sample="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/130.0.0.0 Safari/537.36";
            UserAgentUtils.getBrowser(sample);
            UserAgentUtils.getOperatingSystem(sample);
        });
    }

    MedicalRuntimeWarmup(Runnable initializer) {this.initializer=initializer;}

    @Override public void afterPropertiesSet() {
        long started=System.nanoTime();
        initializer.run();
        LOG.info("医疗通道共享客户端解析器启动预热已完成，耗时{}毫秒",(System.nanoTime()-started)/1_000_000L);
    }
}
