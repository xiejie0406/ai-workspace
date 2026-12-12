package com.ruoyi.mixun.integration;

import java.util.Map;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.IUserService;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MixunLocalCorsSecurityTest {
    private static final String ORIGIN="http://127.0.0.1:9096";
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private final UserTokenOperator tokens=mock(UserTokenOperator.class);
    private final IUserService users=mock(IUserService.class);
    @BeforeAll void initialize(){
        context=new AnnotationConfigWebApplicationContext();context.setServletContext(new MockServletContext());context.getEnvironment().setActiveProfiles("mixun-cors-test");
        context.getEnvironment().getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource("test",Map.of("mixun.enabled","true")));
        context.addBeanFactoryPostProcessor(factory->{factory.registerSingleton("testMemberTokens",tokens);factory.registerSingleton("testMemberUsers",users);});
        context.register(MixunApiSecurityConfiguration.class,TestWebConfiguration.class);context.refresh();
        mvc=MockMvcBuilders.webAppContextSetup(context).addFilters(context.getBean("springSecurityFilterChain",jakarta.servlet.Filter.class)).build();
    }
    @BeforeEach void resetIdentity(){reset(tokens,users);SecurityContextHolder.clearContext();}
    @AfterAll void close(){if(context!=null)context.close();}
    @Test void approvedPreflightReturnsExactOriginAndHeadersWithoutMemberAuthentication() throws Exception {
        var response=mvc.perform(options("/mixun/api/qa/list").header("Origin",ORIGIN).header("Access-Control-Request-Method","POST").header("Access-Control-Request-Headers","content-type,x-app-common,x-app-token,authorization"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin",ORIGIN)).andReturn().getResponse();
        String allowed=response.getHeader("Access-Control-Allow-Headers").toLowerCase();for(String name:new String[]{"content-type","x-app-common","x-app-token","authorization"})assertTrue(allowed.contains(name));
        assertTrue(response.getHeader("Access-Control-Allow-Methods").contains("POST"));verifyNoInteractions(tokens,users);
    }
    @Test void otherOriginAndUnknownRequestHeaderAreRejected() throws Exception {
        for(String origin:new String[]{"https://untrusted.example","http://127.0.0.1:9097","null"})mvc.perform(options("/mixun/api/qa/list").header("Origin",origin).header("Access-Control-Request-Method","POST")).andExpect(status().isForbidden()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        mvc.perform(options("/mixun/api/qa/list").header("Origin",ORIGIN).header("Access-Control-Request-Method","POST").header("Access-Control-Request-Headers","x-not-approved")).andExpect(status().isForbidden());verifyNoInteractions(tokens,users);
    }
    @Test void actualProtectedPostStillRequiresMemberButIts401IsReadableByApprovedH5() throws Exception {
        mvc.perform(post("/mixun/api/qa/list").header("Origin",ORIGIN)).andExpect(status().isUnauthorized()).andExpect(header().string("Access-Control-Allow-Origin",ORIGIN));
    }
    @Test void actualApprovedRequestStillAuthenticatesTheExistingMemberSession() throws Exception {
        User user=new User();user.setUid(21L);user.setStatus(0);when(tokens.getUidByToken("test-member")).thenReturn(21L);when(users.getById(21L)).thenReturn(user);
        mvc.perform(post("/mixun/api/qa/list").header("Origin",ORIGIN).header("X-App-Token","test-member")).andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin",ORIGIN));verify(tokens).getUidByToken("test-member");
    }
    @Test void memberTokenAndPreflightDoNotOpenPlatformAdminScope() throws Exception {
        mvc.perform(post("/mixun/admin/user/list").header("Origin",ORIGIN).header("X-App-Token","test-member")).andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        mvc.perform(options("/mixun/admin/user/list").header("Origin",ORIGIN).header("Access-Control-Request-Method","POST")).andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));verifyNoInteractions(tokens,users);
    }
    @Test void websocketPreflightUsesSameLocalAllowlist() throws Exception {
        mvc.perform(options("/mixun/ws").header("Origin","http://localhost:9096").header("Access-Control-Request-Method","GET").header("Access-Control-Request-Headers","authorization,x-app-token")).andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:9096"));
        mvc.perform(options("/mixun/ws").header("Origin","https://untrusted.example").header("Access-Control-Request-Method","GET")).andExpect(status().isForbidden());
    }
    @Test void ordinaryOptionsDoesNotBypassAuthentication() throws Exception {
        mvc.perform(options("/mixun/api/qa/list")).andExpect(status().isUnauthorized());
    }
    @Configuration(proxyBeanMethods=false) @Profile("mixun-cors-test") @EnableWebSecurity @EnableWebMvc
    public static class TestWebConfiguration {
        @Bean TestController testController(){return new TestController();}
        @Bean @Order(100) SecurityFilterChain protectedFallback(HttpSecurity http) throws Exception {return http.csrf(csrf->csrf.disable()).authorizeHttpRequests(auth->auth.anyRequest().authenticated()).exceptionHandling(errors->errors.authenticationEntryPoint((request,response,error)->response.setStatus(401))).build();}
    }
    @RestController @Profile("mixun-cors-test")
    public static class TestController { @PostMapping("/mixun/api/qa/list") public Map<String,Integer> list(){return Map.of("code",0);} }
}
