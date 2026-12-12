package com.yupi.yuaiagent.knowflow.erp.finance.config;

import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceUserContextInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@org.springframework.context.annotation.Lazy
@Configuration
public class FinanceWebConfig implements WebMvcConfigurer {

    private final FinanceUserContextInterceptor financeUserContextInterceptor;

    public FinanceWebConfig(FinanceUserContextInterceptor financeUserContextInterceptor) {
        this.financeUserContextInterceptor = financeUserContextInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(financeUserContextInterceptor)
                .addPathPatterns("/knowflow/erp/finance/**", "/knowflow/erp-ai/finance/**");
    }
}
