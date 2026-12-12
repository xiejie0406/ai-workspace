package com.ruoyi.mixun.common.utils.bean;

import com.google.common.collect.Maps;
import ma.glasnost.orika.MapperFacade;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.impl.DefaultMapperFactory;
import ma.glasnost.orika.metadata.ClassMapBuilder;
import org.springframework.lang.Nullable;

import java.util.*;

/**
 * <p>Bean工具类</p>
 * <p>二次封装orika</p>
 * Orika具有丰富的功能，底层使用Javassist生成字节码，运行效率很高。
 * 支持同字段不同类型转换。
 *
 * @author lyj
 */
public class BeanUtil {
    /**
     * 默认字段工厂
     */
    private static final MapperFactory MAPPER_FACTORY = new DefaultMapperFactory.Builder().build();

    /**
     * 默认字段实例
     */
    private static final MapperFacade MAPPER_FACADE = MAPPER_FACTORY.getMapperFacade();

    /**
     * 自定义映射字段实例集合
     */
    private static final Map<String, MapperFacade> CACHE_MAPPER_FACADE_MAP = Maps.newConcurrentMap();

    /**
     * 复制Bean
     *
     * @param <S>              the type pojo
     * @param <D>              the type pojo
     * @param sourceObject     the source object
     * @param destinationClass the destination class
     * @return d d
     */
    public static <S, D> D map(S sourceObject, Class<D> destinationClass) {
        return MAPPER_FACADE.map(sourceObject, destinationClass);
    }

    /**
     * 映射实体（自定义配置）
     *
     * @param <S>              the type parameter
     * @param <D>              the type parameter
     * @param sourceObject     the source object
     * @param destinationClass the destination class
     * @param configMap        自定义配置
     * @return 映射类对象 d
     */
    public static <S, D> D map(S sourceObject, Class<D> destinationClass, @Nullable Map<String, String> configMap) {
        MapperFacade mapperFacade = getMapperFacade(sourceObject.getClass(), destinationClass, configMap);
        return mapperFacade.map(sourceObject, destinationClass);
    }

    /**
     * 复制Bean
     *
     * @param <S>               the type pojo
     * @param <D>               the type pojo
     * @param sourceObject      the source object
     * @param destinationObject the destination object
     */
    public static <S, D> void map(S sourceObject, D destinationObject) {
        MAPPER_FACADE.map(sourceObject, destinationObject);
    }

    /**
     * 映射实体（自定义配置）
     *
     * @param <S>               the type parameter
     * @param <D>               the type parameter
     * @param sourceObject      the source object
     * @param destinationObject the destination class
     * @param configMap         自定义配置
     * @return 映射类对象 d
     */
    public static <S, D> void map(S sourceObject, D destinationObject, @Nullable Map<String, String> configMap) {
        MapperFacade mapperFacade = getMapperFacade(sourceObject.getClass(), destinationObject.getClass(), configMap);
        mapperFacade.map(sourceObject, destinationObject);
    }

    /**
     * 复制List<Bean>
     *
     * @param <S>              the type pojo
     * @param <D>              the type pojo
     * @param source           源Bean
     * @param destinationClass 目标Bean的Class
     * @return list list
     */
    public static <S, D> List<D> mapAsList(Iterable<S> source, Class<D> destinationClass) {
        return MAPPER_FACADE.mapAsList(source, destinationClass);
    }

    /**
     * 映射集合（自定义配置）
     *
     * @param <S>              the type parameter
     * @param <D>              the type parameter
     * @param source           the source
     * @param destinationClass the destination class
     * @param configMap        自定义配置
     * @return 映射类对象 list
     */
    public static <S, D> List<D> mapAsList(Collection<S> source, Class<D> destinationClass
            , @Nullable Map<String, String> configMap) {
        S t = source.stream().findFirst().orElseThrow(() -> new ExceptionInInitializerError("映射集合，数据集合为空"));
        MapperFacade mapperFacade = getMapperFacade(t.getClass(), destinationClass, configMap);
        return mapperFacade.mapAsList(source, destinationClass);
    }

    /**
     * 复制Set<Bean>
     *
     * @param <S>              the type pojo
     * @param <D>              the type pojo
     * @param source           源Bean
     * @param destinationClass 目标Bean的Class
     * @return set set
     */
    public static <S, D> Set<D> mapAsSet(Iterable<S> source, Class<D> destinationClass) {
        return MAPPER_FACADE.mapAsSet(source, destinationClass);
    }

    /**
     * Map as set set.
     *
     * @param <S>              the type parameter
     * @param <D>              the type parameter
     * @param source           the source
     * @param destinationClass the destination class
     * @param configMap        the config map
     * @return the set
     */
    public static <S, D> Set<D> mapAsSet(Collection<S> source, Class<D> destinationClass
            , @Nullable Map<String, String> configMap) {
        S t = source.stream().findFirst().orElseThrow(() -> new ExceptionInInitializerError("映射集合，数据集合为空"));
        MapperFacade mapperFacade = getMapperFacade(t.getClass(), destinationClass, configMap);
        return mapperFacade.mapAsSet(source, destinationClass);
    }

    /**
     * 获取自定义映射
     *
     * @param configMap 自定义配置
     * @return 映射类对象
     */

    private static <S, D> MapperFacade getMapperFacade(Class<S> sourceClass, Class<D> destinationClass
            , @Nullable Map<String, String> configMap) {
        if (Objects.isNull(configMap) || configMap.isEmpty()) {
            return MAPPER_FACADE;
        }
        String mapKey = sourceClass.getCanonicalName() + "_" + destinationClass.getCanonicalName();
        MapperFacade mapperFacade = CACHE_MAPPER_FACADE_MAP.get(mapKey);
        if (Objects.isNull(mapperFacade)) {
            MapperFactory factory = new DefaultMapperFactory.Builder().build();
            ClassMapBuilder<S, D> classMapBuilder = factory.classMap(sourceClass, destinationClass);
            configMap.forEach(classMapBuilder::field);
            classMapBuilder.byDefault().register();
            mapperFacade = factory.getMapperFacade();
            CACHE_MAPPER_FACADE_MAP.put(mapKey, mapperFacade);
        }
        return mapperFacade;
    }
}
