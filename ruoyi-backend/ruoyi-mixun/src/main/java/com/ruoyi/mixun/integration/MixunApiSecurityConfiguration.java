package com.ruoyi.mixun.integration;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.IUserService;

/** 业务会员只进入会员API，后台继续由若依管理员鉴权与权限注解处理。 */
@Configuration("mixun.apiSecurityConfiguration")
@MixunEnabled
public class MixunApiSecurityConfiguration {
    /** 只开放升级握手的传输入口；会员校验由WebSocket握手拦截器完成。 */
    @Bean("mixunWebSocketSecurityFilterChain") @Order(4)
    SecurityFilterChain websocket(HttpSecurity http) throws Exception {
        return http.securityMatcher("/mixun/ws").csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(localCors("/mixun/ws", true)))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
    }
    private static final String[] PUBLIC = {
        "/mixun/api/user/login", "/mixun/api/user/loginByUserPassword", "/mixun/api/user/wxlogin",
        "/mixun/api/user/loginByWx", "/mixun/api/user/mpLogin", "/mixun/api/user/tiktokLogin",
        "/mixun/api/sms/send", "/mixun/api/app/config", "/mixun/api/rechargeProduct/productList"
    };
    @Bean("mixunApiSecurityFilterChain") @Order(5)
    SecurityFilterChain api(HttpSecurity http, UserTokenOperator tokens, IUserService users) throws Exception {
        http.securityMatcher("/mixun/api/**")
            .cors(cors -> cors.configurationSource(localCors("/mixun/api/**", false)))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.requestMatchers(PUBLIC).permitAll().anyRequest().hasAuthority("MIXUN_MEMBER"))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((request,response,error) -> unauthorized(response)));
        http.addFilterBefore(new OncePerRequestFilter() {
            @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
                String auth = request.getHeader("Authorization");
                String token = auth != null && auth.startsWith("Bearer ") ? auth.substring(7) : request.getHeader("X-App-Token");
                if (token != null && !token.isBlank()) {
                    Long uid = tokens.getUidByToken(token);
                    var user = uid == null ? null : users.getById(uid);
                    if (uid != null && uid > 0 && user != null && Integer.valueOf(0).equals(user.getStatus())) {
                        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("mixun:"+uid, null, List.of(new SimpleGrantedAuthority("MIXUN_MEMBER"))));
                    }
                }
                chain.doFilter(request,response);
            }
        }, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
    /** 仅密询本地H5需要的跨域；不注册全局CorsFilter或放开业务认证。 */
    private static CorsConfigurationSource localCors(String path, boolean preflightOnly) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://127.0.0.1:9096", "http://localhost:9096"));
        configuration.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "X-App-Common", "X-App-Token", "Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(300L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration(path, configuration);
        // WebSocket真实GET继续由原握手origin白名单与会员token校验，不改变既有小程序握手来源。
        return request -> preflightOnly && !CorsUtils.isPreFlightRequest(request) ? null : source.getCorsConfiguration(request);
    }
    private static void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(401); response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"msg\":\"请先登录密询会员账号\"}");
    }
}
