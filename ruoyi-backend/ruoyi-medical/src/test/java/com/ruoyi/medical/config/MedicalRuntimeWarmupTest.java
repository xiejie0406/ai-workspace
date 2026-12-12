package com.ruoyi.medical.config;

import static org.assertj.core.api.Assertions.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.ContextRefreshedEvent;

class MedicalRuntimeWarmupTest {
    @Test void warmupCompletesDuringBeanInitializationBeforeContextReadiness() {
        AtomicInteger calls=new AtomicInteger();AtomicInteger callsAtRefresh=new AtomicInteger();
        try(var context=new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource("medical-warmup-test",java.util.Map.of("medical.enabled","true")));
            context.registerBean(MedicalRuntimeWarmup.class,()->new MedicalRuntimeWarmup(calls::incrementAndGet));
            context.addApplicationListener(event->{if(event instanceof ContextRefreshedEvent)callsAtRefresh.set(calls.get());});
            context.refresh();
            assertThat(calls).hasValue(1);
            assertThat(callsAtRefresh).hasValue(1);
        }
    }
}
