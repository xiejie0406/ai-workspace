//package com.ruoyi.config;
//
//import com.ruoyi.common.utils.DateUtils;
//import com.ruoyi.common.utils.StringUtils;
//import com.ruoyi.config.log.DingDingLogPushHandler;
//import com.ruoyi.domain.AppDictionary;
//import com.ruoyi.service.AppService;
//import com.ruoyi.service.IAppDictionaryService;
//import lombok.extern.slf4j.Slf4j;
//import org.aspectj.lang.JoinPoint;
//import org.aspectj.lang.annotation.AfterReturning;
//import org.aspectj.lang.annotation.Aspect;
//import org.aspectj.lang.reflect.MethodSignature;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//
//import java.util.Date;
//
//@Aspect
//@Component
//@Slf4j(topic = "redis_log")
//public class RedisAspect {
//
//    private volatile Integer sysSetPrintRedisLogSwitch = null;
//
//    @Autowired
//    private IAppDictionaryService appDictionaryService;
//
//    @Autowired
//    private DingDingLogPushHandler dingDingLogPushHandler;
//
//    @AfterReturning(pointcut = "execution(* org.redisson.api.RedissonClient.* (..))",
//            returning = "returnValue")
//    public void log(JoinPoint joinPoint, Object returnValue) {
//        try {
//            if(sysSetPrintRedisLogSwitch == null){
//                AppDictionary appDictionary = appDictionaryService.getByGroupKey("sysSet", "sysSetPrintRedisLogSwitch");
//                if (appDictionary != null) {
//                    sysSetPrintRedisLogSwitch = Integer.valueOf(appDictionary.getItemValue());
//                }
//            }
//            if (sysSetPrintRedisLogSwitch != null && sysSetPrintRedisLogSwitch.equals("1")) {
//                Object[] args = joinPoint.getArgs(); // 参数值
//                String[] argNames = ((MethodSignature) joinPoint.getSignature()).getParameterNames(); // 参数名
//                Date date = new Date();
//                log.info("redis操作日志：时间={}，参数名={}，参数值={}", DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, date),
//                        argNames, args);
//            }
//        }catch (Exception e){
//            dingDingLogPushHandler.pushMessage("RedisAspect 异常{}");
//        }
//
//    }
//    public void reset(){
//        this.sysSetPrintRedisLogSwitch = null;
//    }
//
//}
