package com.ruoyi.paiflow.adapter.legacy;
import java.lang.reflect.Method;import java.util.*;import org.junit.jupiter.api.Test;import org.springframework.core.annotation.AnnotatedElementUtils;import org.springframework.core.io.support.PathMatchingResourcePatternResolver;import org.springframework.core.type.classreading.CachingMetadataReaderFactory;import org.springframework.web.bind.annotation.*;import static org.junit.jupiter.api.Assertions.*;
/** 只读取编译类的Spring合并注解；不创建ApplicationContext、HTTP服务或Provider。 */
class LegacyRouteUniquenessTest {
 @Test void currentControllersDoNotShadowMigratedRealEndpoints()throws Exception{
  var resolver=new PathMatchingResourcePatternResolver();var reader=new CachingMetadataReaderFactory(resolver);var routes=new TreeMap<String,Method>();int declarations=0;
  for(var resource:resolver.getResources("classpath*:com/ruoyi/paiflow/**/*Controller.class")){
   var name=reader.getMetadataReader(resource).getClassMetadata().getClassName();var type=Class.forName(name,false,getClass().getClassLoader());if(!AnnotatedElementUtils.hasAnnotation(type,RestController.class))continue;
   var base=AnnotatedElementUtils.findMergedAnnotation(type,RequestMapping.class);String[] prefixes=base==null||base.path().length==0?new String[]{""}:base.path();
   for(var method:type.getDeclaredMethods()){
    var mapping=AnnotatedElementUtils.findMergedAnnotation(method,RequestMapping.class);if(mapping==null)continue;String[] suffixes=mapping.path().length==0?new String[]{""}:mapping.path();var verbs=mapping.method().length==0?RequestMethod.values():mapping.method();
    for(String prefix:prefixes)for(String suffix:suffixes)for(var verb:verbs){String path=(prefix+"/"+suffix).replaceAll("/+","/");String key=verb+" "+path+" consumes="+sorted(mapping.consumes())+" produces="+sorted(mapping.produces())+" params="+sorted(mapping.params())+" headers="+sorted(mapping.headers());var previous=routes.putIfAbsent(key,method);assertTrue(previous==null||previous.equals(method),()->"同一Spring路由由两个方法占用: "+key+" / "+previous+" / "+method);declarations++;}
   }
  }
  assertTrue(declarations>300,"必须实际覆盖当前Controller声明，不能空扫描通过");
 }
 private static String sorted(String[] values){var copy=values.clone();Arrays.sort(copy);return Arrays.toString(copy);}
}
