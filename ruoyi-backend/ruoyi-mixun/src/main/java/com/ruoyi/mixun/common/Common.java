package com.ruoyi.mixun.common;

import com.google.gson.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;

import java.lang.reflect.Type;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * @author solom
 * @classname Common.java
 * @date 2020-08-24 17:00
 * @since: jdk 1.8
 */
public final class Common {

    public final static DateTimeFormatter dayDTF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public final static DateTimeFormatter monthDTF = DateTimeFormatter.ofPattern("yyyy-MM");

    public final static DateTimeFormatter hourDTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00:00");

    public final static DateTimeFormatter dayTimeDTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public final static DateTimeFormatter DTF_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");


    public final static DateTimeFormatter ssDTF = DateTimeFormatter.ofPattern("ss");

    public final static DateTimeFormatter mmDTF = DateTimeFormatter.ofPattern("mm");

    public final static DateTimeFormatter hhDTF = DateTimeFormatter.ofPattern("HH");

    public final static Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new JsonSerializer<LocalDate>() {
                @Override
                public JsonElement serialize(LocalDate src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                }
            }).registerTypeAdapter(LocalDate.class, new JsonDeserializer<LocalDate>() {
                @Override
                public LocalDate deserialize(JsonElement json, Type type,
                                             JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDate();
                    } else {
                        return LocalDate.parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    }
                }
            })
            .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                @Override
                public JsonElement serialize(LocalDateTime src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }
            }).registerTypeAdapter(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
                @Override
                public LocalDateTime deserialize(JsonElement json, Type type,
                                                 JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDateTime();
                    } else {
                        return LocalDateTime
                                .parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    }
                }
            }).setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();

    public final static Gson lower_case_with_underscores_gson = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new JsonSerializer<LocalDate>() {
                @Override
                public JsonElement serialize(LocalDate src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                }
            }).registerTypeAdapter(LocalDate.class, new JsonDeserializer<LocalDate>() {
                @Override
                public LocalDate deserialize(JsonElement json, Type type,
                                             JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDate();
                    } else {
                        return LocalDate.parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    }
                }
            })
            .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                @Override
                public JsonElement serialize(LocalDateTime src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }
            }).registerTypeAdapter(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
                @Override
                public LocalDateTime deserialize(JsonElement json, Type type,
                                                 JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDateTime();
                    } else {
                        return LocalDateTime
                                .parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    }
                }
            }).setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();

    public final static Gson identityGson = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new JsonSerializer<LocalDate>() {
                @Override
                public JsonElement serialize(LocalDate src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                }
            }).registerTypeAdapter(LocalDate.class, new JsonDeserializer<LocalDate>() {
                @Override
                public LocalDate deserialize(JsonElement json, Type type,
                                             JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDate();
                    } else {
                        return LocalDate.parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    }
                }
            })
            .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                @Override
                public JsonElement serialize(LocalDateTime src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }
            }).registerTypeAdapter(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
                @Override
                public LocalDateTime deserialize(JsonElement json, Type type,
                                                 JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDateTime();
                    } else {
                        return LocalDateTime
                                .parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    }
                }
            }).setFieldNamingPolicy(FieldNamingPolicy.IDENTITY).create();


    public final static Gson underscoresGson = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new JsonSerializer<LocalDate>() {
                @Override
                public JsonElement serialize(LocalDate src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                }
            }).registerTypeAdapter(LocalDate.class, new JsonDeserializer<LocalDate>() {
                @Override
                public LocalDate deserialize(JsonElement json, Type type,
                                             JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDate();
                    } else {
                        return LocalDate.parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    }
                }
            })
            .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                @Override
                public JsonElement serialize(LocalDateTime src, Type typeOfSrc,
                                             JsonSerializationContext context) {
                    return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }
            }).registerTypeAdapter(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
                @Override
                public LocalDateTime deserialize(JsonElement json, Type type,
                                                 JsonDeserializationContext jsonDeserializationContext) throws JsonParseException {
                    String datetime = json.getAsJsonPrimitive().getAsString();
                    if (StringUtils.isNumeric(datetime)) {
                        Date d = new Date(Long.parseLong(datetime));
                        Instant instant = d.toInstant();
                        ZoneId zoneId = ZoneId.systemDefault();
                        return instant.atZone(zoneId).toLocalDateTime();
                    } else {
                        return LocalDateTime
                                .parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    }
                }
            }).setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();


    public static String getPackageName(RedisTemplate redis, String ch) {
        if (StringUtils.isEmpty(ch) || redis.opsForValue().get("package_name:" + ch) == null) {
            return "com.yuliao520.datechat";
        }
        String packageName = (String) redis.opsForValue().get("package_name:" + ch);
        return packageName.replace("\"", "");
    }

    public static void incr(RedisTemplate redis, String key, int value) {
        redis.opsForValue().increment(key, value);
    }

    private static final char[] HEX_DIGITS = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};

    private static String getFormattedText(byte[] bytes) {
        int len = bytes.length;
        StringBuilder buf = new StringBuilder(len * 2);
        // 把密文转换成十六进制的字符串形式
        for (int j = 0; j < len; j++) {
            buf.append(HEX_DIGITS[(bytes[j] >> 4) & 0x0f]);
            buf.append(HEX_DIGITS[bytes[j] & 0x0f]);
        }
        return buf.toString();
    }


    public static String sha1(String str) {
        if (str == null) {
            return null;
        }
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA1");
            messageDigest.update(str.getBytes());
            return getFormattedText(messageDigest.digest());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void main(String[] args) {
        long timestamp = 1635408900;
        String nonce = "aaa";
        String s = sha1("1bd9175fc06210e9bb3ed94519fccf96"+ timestamp +nonce);
        System.out.println(s);
    }
}
