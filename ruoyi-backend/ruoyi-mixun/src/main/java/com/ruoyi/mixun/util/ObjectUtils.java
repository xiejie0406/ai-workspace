/**
 * Copyright &copy; 2012-2014 <a href="https://github.com/thinkgem/jeesite">JeeSite</a> All rights reserved.
 */
package com.ruoyi.mixun.util;

import cn.hutool.core.convert.impl.DateConverter;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.google.common.base.CaseFormat;
import com.google.common.base.Joiner;
import com.ruoyi.mixun.common.utils.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 对象操作工具类, 继承org.apache.commons.lang3.ObjectUtils类
 *
 * @author ThinkGem
 * @version 2014-6-29
 */
public class ObjectUtils extends org.apache.commons.lang3.ObjectUtils {

    /**
     * 注解到对象复制，只复制能匹配上的方法。
     *
     * @param annotation
     * @param object
     */
    public static void annotationToObject(Object annotation, Object object) {
        if (annotation != null) {
            Class<?> annotationClass = annotation.getClass();
            Class<?> objectClass = object.getClass();
            for (Method m : objectClass.getMethods()) {
                if (StringUtils.startsWith(m.getName(), "set")) {
                    try {
                        String s = StringUtils.uncapitalize(StringUtils.substring(m.getName(), 3));
                        Object obj = annotationClass.getMethod(s).invoke(annotation);
                        if (obj != null && !"".equals(obj.toString())) {
                            if (object == null) {
                                object = objectClass.newInstance();
                            }
                            m.invoke(object, obj);
                        }
                    } catch (Exception e) {
                        // 忽略所有设置失败方法
                    }
                }
            }
        }
    }

    /**
     * 序列化对象
     *
     * @param object
     * @return
     */
    public static byte[] serialize(Object object) {
        ObjectOutputStream oos = null;
        ByteArrayOutputStream baos = null;
        try {
            if (object != null) {
                baos = new ByteArrayOutputStream();
                oos = new ObjectOutputStream(baos);
                oos.writeObject(object);
                return baos.toByteArray();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 反序列化对象
     *
     * @param bytes
     * @return
     */
    public static Object unserialize(byte[] bytes) {
        ByteArrayInputStream bais = null;
        try {
            if (bytes != null && bytes.length > 0) {
                bais = new ByteArrayInputStream(bytes);
                ObjectInputStream ois = new ObjectInputStream(bais);
                return ois.readObject();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }


    /**
     * 对象转map
     *
     * @param obj
     * @return
     */
//    public static Map<String, String> convertToMap(Object obj) {
//        try {
//            if (obj instanceof Map) {
//                return (Map) obj;
//            }
//            ConvertUtilsBean convertUtils = BeanUtilsBean.getInstance().getConvertUtils();
//            //这个时间格式化会把长的long值转成日期
////            DateConverter dateConverter = new DateConverter();
////            dateConverter.setPattern("yyyy-MM-dd HH:mm:ss");
////            convertUtils.register(dateConverter, String.class);
//
//            Map<String, String> returnMap = BeanUtils.describe(obj);
//            returnMap.remove("class");
//            return returnMap;
//        } catch (IllegalAccessException e1) {
//            e1.getMessage();
//        } catch (InvocationTargetException e2) {
//            e2.getMessage();
//        } catch (NoSuchMethodException e3) {
//            e3.getMessage();
//        }
//        return new HashMap();
//    }



    /**
     * 对象转map，删除一些属性
     *
     * @param obj
     * @param removeFiles 要删除的属性
     * @return
     */
//    public static Map<String, String> convertToMap(Object obj, Set<String> removeFiles) {
//        try {
//            if (obj instanceof Map) {
//                return (Map) obj;
//            }
//            ConvertUtilsBean convertUtils = BeanUtilsBean.getInstance().getConvertUtils();
//            //时间字段默认返回格式：Thu Sep 16 17:32:02 CST 2021
//            //转成yyyy-MM-dd HH:mm:ss格式
//            DateConverter dateConverter = new DateConverter();
//            dateConverter.setPattern("yyyy-MM-dd HH:mm:ss");
//            convertUtils.register(dateConverter, String.class);
//
//            Map<String, String> returnMap = BeanUtils.describe(obj);
//            returnMap.remove("class");
//            for (String removeFile : removeFiles) {
//                returnMap.remove(removeFile);
//            }
//            return returnMap;
//        } catch (IllegalAccessException e1) {
//            e1.getMessage();
//        } catch (InvocationTargetException e2) {
//            e2.getMessage();
//        } catch (NoSuchMethodException e3) {
//            e3.getMessage();
//        }
//        return new HashMap();
//    }


    public static Map<String, String> objectToMap(Object obj, Set<String> removeFiles) throws IllegalAccessException {
        Map<String, String> map = new HashMap<String,String>();
        Class<?> clazz = obj.getClass();
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            String fieldName = field.getName();
            String value = StringUtils.nvl(field.get(obj), "").toString();
            map.put(fieldName, value);
        }
        for (String removeFile : removeFiles) {
            map.remove(removeFile);
        }
        return map;
    }


    /**
     * map装对象，下杆转驼峰
     *
     * @param map
     * @param clazz
     * @param <T>
     * @return
     */
    public static <T> T toCamelCase(Map<String, String> map, Class<T> clazz) {
        Map var = new HashMap();
        map.forEach((k, v) -> {
            String s = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, k);
            var.put(s, v);
        });
        T bean = JSON.parseObject(JSON.toJSONString(var), clazz);
        return bean;
    }


    /**
     * map的string，map的key转下杆
     *
     * @param map
     * @return
     */
    public static String mapKeyUnderscoreToString(Map<String, String> map) {
        if (map == null)
            return null;
        try {
            Map var = new HashMap();
            map.forEach((k, v) -> {
                String s = CaseFormat.LOWER_CAMEL.to(CaseFormat.LOWER_UNDERSCORE, k);
                var.put(s, v);
            });
            return JSONObject.toJSON(var).toString();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }



    /**
     * @desc 将对象转换成指定String
     * @param <T>
     * @param t
     * @return
     */
    public static <T> String objectToStr(T t) {
        List<String> list = new ArrayList<String>();
        String[] fieldNames = getFiledName(t);
        for (int i = 0; i < fieldNames.length; i++) {
            String name = fieldNames[i];
            Object value = getFieldValueByName(name, t);
            if (null != value) {
                if (getFiledType(name, t).equals(Date.class)) {
                    value = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Date)value);
                }
                list.add(name + " : " + value);
            }
        }
        if (CollectionUtils.isNotEmpty(list)) {
            return Joiner.on("\r").skipNulls().join(list);
        }
        return null;
    }

    /**
     * @desc 获取属性名数组
     * @param o
     * @return
     */
    private static String[] getFiledName(Object o) {
        Field[] fields = o.getClass().getDeclaredFields();
        String[] fieldNames = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            fieldNames[i] = fields[i].getName();
        }
        return fieldNames;
    }


    /**
     * @desc 获取属性名集合
     * @param o
     * @return
     */
    public static Set<String> getFiledNames(Object o) {
        Field[] fields = o.getClass().getDeclaredFields();
        Set<String> fieldNames = new HashSet<>();
        for (int i = 0; i < fields.length; i++) {
            fieldNames.add(fields[i].getName());
        }
        return fieldNames;
    }


    /**
     * @desc 根据属性名获取属性值
     * @param fieldName
     * @param o
     * @return
     */
    private static Object getFieldValueByName(String fieldName, Object o) {
        try {
            String firstLetter = fieldName.substring(0, 1).toUpperCase();
            String getter = "get" + firstLetter + fieldName.substring(1);
            Method method = o.getClass().getMethod(getter, new Class[] {});
            Object value = method.invoke(o, new Object[] {});
            return value;
        } catch (Exception e) {
//            logger.error("获取属性值失败！" + e, e);
        }
        return null;
    }

    /**
     * @desc 获取属性的数据类型
     * @param fieldName
     * @param o
     * @return
     */
    private static Object getFiledType(String fieldName, Object o) {
        Field[] fields = o.getClass().getDeclaredFields();
        for (Field field : fields) {
            if (Objects.equals(fieldName, field.getName())) {
                return field.getType();
            }
        }
        return null;
    }

}
