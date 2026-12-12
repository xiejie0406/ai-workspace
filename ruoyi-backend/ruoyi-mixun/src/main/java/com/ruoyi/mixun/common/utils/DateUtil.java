package com.ruoyi.mixun.common.utils;

import cn.hutool.core.date.DateTime;
import org.apache.commons.lang3.StringUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class DateUtil {

    public static DateTimeFormatter dateTimeFormatter = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());

    public static DateTimeFormatter dateTimeFormatter2 = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());

    public static DateTimeFormatter dateFormatter = DateTimeFormatter
            .ofPattern("yyyy-MM-dd")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());
    public static DateTimeFormatter dateFormatter2 = DateTimeFormatter
            .ofPattern("yyyyMMdd")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());

    public static DateTimeFormatter dateFormatter3 = DateTimeFormatter
            .ofPattern("yyyyMM")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());

    public static DateTimeFormatter dateFormatter4 = DateTimeFormatter
            .ofPattern("yyyyMMddmm")
            .withLocale(Locale.CHINA)
            .withZone(ZoneId.systemDefault());

    private static SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

    public static String getDateStrFromTimestamp(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(new Date(timestamp));
    }

    public static String formatDateTime(Date date) {
        return dateTimeFormatter.format(date.toInstant());
    }

    public static String formatDateTime2(Date date) {
        return dateTimeFormatter2.format(date.toInstant());
    }


    public static String formatDate(Date date) {
        return dateFormatter.format(date.toInstant());
    }


    public static Date formatDateToDate(Date date) {
        return parseDateStr(dateFormatter.format(date.toInstant()));
    }

    public static String formatDate2(Date date) {
        return dateFormatter2.format(date.toInstant());
    }

    public static String formatDate2() {
        return dateFormatter2.format(new Date().toInstant());
    }

    public static String formatDate3(Date date) {
        return dateFormatter3.format(date.toInstant());
    }

    public static Long formatDate4(String dateStr) {
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHH");
        try {
            Date parse = format.parse(dateStr);
            return parse.getTime();
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }

    public static Long formatDate4OpenApi(String dateStr) {
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHH");
        if(dateStr.length() == 14) {
            format = new SimpleDateFormat("yyyyMMddHHmmss");
        }
        try {
            Date parse = format.parse(dateStr);
            return parse.getTime();
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }


    public static String formatYesterdayDate(Date date) {
        return dateFormatter.format(date.toInstant().minusSeconds(86400L));
    }

    public static String formatTomorrowDate(Date date) {
        return dateFormatter.format(date.toInstant().plusSeconds(86400L));
    }

    public static String formatLocalDateTime(LocalDateTime localDateTime) {
        return dateTimeFormatter.format(localDateTime);
    }

    public static String formatLocalDate(LocalDate localDate) {
        return dateFormatter.format(localDate);
    }

    public static String formatLocalDateTimeToDateStr(LocalDateTime localDateTime) {
        return dateFormatter.format(localDateTime);
    }

    public static String formatLocalDateTimeToDateStr2(LocalDateTime localDateTime) {
        return dateFormatter2.format(localDateTime);
    }

    public static Date parseStr(String dateTimeStr) {
        return parseLocalDateTime(LocalDateTime.parse(dateTimeStr, dateTimeFormatter));
    }

    public static Date parseDateStr(String dateStr) {
        try {
            return dateFormat.parse(dateStr);
        } catch (ParseException e) {
            return new Date();
        }
    }

    public static LocalDateTime stringToLocalDateTime(String dateTimeStr) {
        return LocalDateTime.parse(dateTimeStr, dateTimeFormatter);
    }

    public static Date parseLocalDateTime(LocalDateTime localDateTime) {
        return Date.from(localDateTime.toInstant(ZoneOffset.of("+8")));
    }

    public static Date parseLocalDate(LocalDate localDate) {
        return Date.from(localDate.atStartOfDay().toInstant(ZoneOffset.of("+8")));
    }

    public static long timeDiff(LocalDateTime t1, LocalDateTime t2) {
        return Duration.between(t1, t2).toMillis();
    }

    public static long timeDiff(Date d1, Date d2) {
        long duration = d1.getTime() - d2.getTime();
        if (duration < 0) {
            duration = -1 * duration;
        }
        return duration;
    }

    public static String transferDateTimeFormat(String originalDateTimeStr, String fromPattern, String toPattern) {
        DateTimeFormatter f =
                DateTimeFormatter.ofPattern(fromPattern).withLocale(Locale.CHINA).withZone(ZoneId.systemDefault());
        DateTimeFormatter t =
                DateTimeFormatter.ofPattern(toPattern).withLocale(Locale.CHINA).withZone(ZoneId.systemDefault());
        return t.format(f.parse(originalDateTimeStr));
    }

    public static boolean isDateBetween(Date now, Date start, Date end) {
        // include start & end
        return (now.compareTo(start) >= 0) && (now.compareTo(end) <= 0);
    }

    public static boolean isDateBetween2(Date now, Date start, Date end) {
        // include start & exclude end
        return (now.compareTo(start) >= 0) && (now.compareTo(end) < 0);
    }

    public static boolean isToday(Date date) {
        Date now = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return StringUtils.equals(sdf.format(now), sdf.format(date));
    }

    public static boolean isToday(long timestamp) {
        Date now = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return StringUtils.equals(sdf.format(now), sdf.format(new Date(timestamp)));
    }

    public static Date normalizeDate(Date date) {
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        c.set(Calendar.HOUR, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        return c.getTime();
    }

    public static String getStartDateFromNow(int startDayOfWeek) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDateTime today = LocalDateTime.now();
        int todayDayOfWeek = today.getDayOfWeek().getValue();
        int delta = todayDayOfWeek - startDayOfWeek;
        String startDate;
        if (delta > 0) {
            startDate = today.minusDays(delta).format(formatter);
        } else if (delta < 0) {
            startDate = today.minusDays(delta + 7).format(formatter);
        } else {
            startDate = today.format(formatter);
        }
        return startDate;
    }

    public static int getYearFromIdCardNo(String idCardNo) {
        if (idCardNo.length() == 18) {
            return Integer.parseInt(idCardNo.substring(6, 10));
        }
        return -1;
    }

    public static long getTomorrowStartTimestamp() {
        Date tomorrow = normalizeDate(Date.from(LocalDateTime.now().plusDays(1).toInstant(ZoneOffset.of("+8"))));
        return tomorrow.getTime();
    }

    public static int getWeekOfYear() {
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        calendar.setTime(now);

        int year = calendar.get(Calendar.YEAR);
        int week = calendar.get(Calendar.WEEK_OF_YEAR);
        int month = calendar.get(Calendar.MONTH);
        if (month >= 11 && week <= 1) {
            week += 52;
        }

        return year * 100 + week;
    }

    public static Date getThisWeekMonday(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        // 获得当前日期是一个星期的第几天
        int dayWeek = cal.get(Calendar.DAY_OF_WEEK);
        if (1 == dayWeek) {
            cal.add(Calendar.DAY_OF_MONTH, -1);
        }
        // 设置一个星期的第一天，按中国的习惯一个星期的第一天是星期一
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        // 获得当前日期是一个星期的第几天
        int day = cal.get(Calendar.DAY_OF_WEEK);
        // 根据日历的规则，给当前日期减去星期几与一个星期第一天的差值
        cal.add(Calendar.DATE, cal.getFirstDayOfWeek() - day);
        return cal.getTime();
    }


    /**
     * 获取当前日期的周一日期，yyyyMMdd
     * 周一为星期的开始
     *
     * @return
     */
    public static String getWeekMonday(DateTime dateTime) {
        return cn.hutool.core.date.DateUtil.format(cn.hutool.core.date.DateUtil.beginOfWeek(dateTime, true), "yyyyMMdd");
    }

    /**
     * 获得当前日期,yyyyMMdd
     * @param dateTime
     * @return
     */
    public static String getDateStr(DateTime dateTime){
        return cn.hutool.core.date.DateUtil.format(dateTime,"yyyyMMdd");
    }

    public static int getThisWeekMondayAsInt(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Date thisWeekMonday = getThisWeekMonday(date);
        return Integer.parseInt(sdf.format(thisWeekMonday).replace("-", ""));
    }

    /**
     * 求两个时间相差的时间单位
     *
     * @param startDate 小时间
     * @param endDate   大时间
     * @param type      分别为  Calendar.DATE,Calendar.HOUR,Calendar.MINUTE
     * @return 相差数量
     */
    public static long minusTime(Date startDate, Date endDate, int type) {
        if (startDate == null || endDate == null) {
            return Integer.MAX_VALUE;
        }
        long diffMillis = Math.abs(endDate.getTime() - startDate.getTime());
        switch (type) {
            case Calendar.DATE:
                return TimeUnit.DAYS.convert(diffMillis, TimeUnit.MILLISECONDS);
            case Calendar.HOUR:
                return TimeUnit.HOURS.convert(diffMillis, TimeUnit.MILLISECONDS);
            case Calendar.MINUTE:
                return TimeUnit.MINUTES.convert(diffMillis, TimeUnit.MILLISECONDS);
            default:
                return Integer.MAX_VALUE;
        }
    }

    public static Date getNextWeekMonday(Date date) {
        Calendar cal = Calendar.getInstance();
        //先获取当前周周一的日期
        cal.setTime(getThisWeekMonday(date));
        //当前周一的时间加7天就是下周一
        cal.add(Calendar.DATE, 7);
        return cal.getTime();
    }

    public static Date getTodayStartTime() {
        Calendar todayStart = Calendar.getInstance();
        todayStart.set(Calendar.HOUR, 0);
        todayStart.set(Calendar.MINUTE, 0);
        todayStart.set(Calendar.SECOND, 0);
        todayStart.set(Calendar.MILLISECOND, 0);
        return todayStart.getTime();
    }

    public static Date getTodayEndTime() {
        Calendar todayEnd = Calendar.getInstance();
        todayEnd.set(Calendar.HOUR, 23);
        todayEnd.set(Calendar.MINUTE, 59);
        todayEnd.set(Calendar.SECOND, 59);
        todayEnd.set(Calendar.MILLISECOND, 999);
        return todayEnd.getTime();
    }

    public static int dateDiff(String d1, String d2, DateTimeFormatter formatter) {
        LocalDate date1 = tranLocalDate(d1, formatter);
        LocalDate date2 = tranLocalDate(d2, formatter);

        return (int) (date1.toEpochDay() - date2.toEpochDay());
    }

    public static Date getMinDateTime() {
        String minDateStr = "1970-01-01 00:00:00";
        return parseStr(minDateStr);
    }

    public static int dayDiff(LocalDate t1, LocalDate t2) {
        return (int) (t1.toEpochDay() - t2.toEpochDay());
    }

    /**
     * 拿到今天剩余的秒数
     *
     * @return
     */
    public static long getTodayRemainTime() {
        LocalDateTime midnight = LocalDateTime.now().plusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        return ChronoUnit.SECONDS.between(LocalDateTime.now(), midnight);
    }

    /**
     * 拿到今天剩余的毫秒数
     *
     * @return
     */
    public static long getTodayRemainTimeMILLIS() {
        LocalDateTime midnight = LocalDateTime.now().plusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        return ChronoUnit.MILLIS.between(LocalDateTime.now(), midnight);
    }

    /**
     * 拿到今天到本周剩余的秒数
     *
     * @return
     */
    public static long getToWeekRemainTime() {
        LocalDateTime midnight = LocalDateTime.now().plusDays(getWeekMonthYear()).withHour(0).withMinute(0).withSecond(0).withNano(0);
        return ChronoUnit.SECONDS.between(LocalDateTime.now(), midnight);
    }

    /**
     * 获取这个星期剩余天数
     * @return
     */
    public static int getWeekMonthYear(){
        Calendar calendar = Calendar.getInstance();
        Date today = new Date();
        calendar.setTime(today);
        int weekDay = calendar.get(Calendar.DAY_OF_WEEK);
        if (weekDay == 1) {
            weekDay = 7;
        } else {
            weekDay = weekDay - 1;
        }
        weekDay = 7 - weekDay;
        return weekDay;
    }

    /**
     * 拿到剩余离结束日期剩余的时间
     * @param endTime
     * @return
     */
    public static long getRemainTime(LocalDateTime endTime){
        return ChronoUnit.SECONDS.between(LocalDateTime.now(),endTime);
    }

    /**
     * 拿到剩余离结束日期剩余的时毫秒数
     * @param endTime
     * @return
     */
    public static long getRemainMillis(LocalDateTime endTime){
        return ChronoUnit.MILLIS.between(LocalDateTime.now(),endTime);
    }

    /**
     * 获得本周第一天
     *
     * @return
     */
    public static LocalDateTime getStartOfWeek() {
        return LocalDate.now().with(DayOfWeek.MONDAY).atStartOfDay();
    }


    /**
     * 获得本周某一天
     *
     * @return
     */
    public static LocalDateTime getDayOfWeek(DayOfWeek dayOfWeek) {
        return LocalDate.now().with(dayOfWeek).atStartOfDay();
    }

    /**
     * 获得昨天Date
     *
     * @return
     */
    public static Date getYesterdayTime() {
        LocalDate localDate = LocalDate.now().minusDays(1);
        ZoneId zone = ZoneId.systemDefault();
        Instant instant = localDate.atStartOfDay().atZone(zone).toInstant();
        return Date.from(instant);
    }

    public static int daysBetween(Date startDate, Date endDate) {
        return (int) ((endDate.getTime() - startDate.getTime()) / (1000 * 3600 * 24));
    }

    public static LocalDateTime tranLocalDateTime(Date date) {
        Instant instant = date.toInstant();
        ZoneId zoneId = ZoneId.systemDefault();

        return instant.atZone(zoneId).toLocalDateTime();
    }

    public static LocalDate tranLocalDate(String dateStr, DateTimeFormatter fmt){
        LocalDate date = LocalDate.parse(dateStr, fmt);
        return date;
    }

    public static Date tranDate(LocalDateTime localDateTime) {
        ZoneId zoneId = ZoneId.systemDefault();
        ZonedDateTime zdt = localDateTime.atZone(zoneId);
        return Date.from(zdt.toInstant());
    }

    public static LocalDate parseDateToLocalDate(Date date) {
        Instant instant = date.toInstant();
        ZoneId zoneId = ZoneId.systemDefault();
        return instant.atZone(zoneId).toLocalDate();
    }
    public static LocalDateTime parseDateToLocalDateTime(Date date) {
        Instant instant = date.toInstant();
        ZoneId zoneId = ZoneId.systemDefault();
        return instant.atZone(zoneId).toLocalDateTime();
    }

    /**
     * addDay
     * @param dateStr yyyyMMdd
     * @param dayCount
     * @return yyyyMMdd
     */
    public static String addDay(String dateStr, Integer dayCount) {
        LocalDate localDate = LocalDate.parse(dateStr, dateFormatter2);
        LocalDate yesterday = localDate.plusDays(dayCount);
        return dateFormatter2.format(yesterday);
    }

    public static Date addDay(Date date, Integer dayCount) {
        LocalDateTime localDateTime = tranLocalDateTime(date);
        return tranDate(localDateTime.plusDays(dayCount));
    }

    public static Date getNowAccurateToSecond() {
        Date date = new Date();
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    public static Date plusSeconds(Date date, Integer sec) {
        Calendar now = Calendar.getInstance();
        now.setTime(date);
        now.add(Calendar.SECOND,sec);
        Date dt1= now.getTime();
        return dt1;
    }

    public static LocalDateTime parseLongToLocalDateTime(long timestamp) {
        Instant instant = Instant.ofEpochMilli(timestamp);
        ZoneId zone = ZoneId.systemDefault();
        return LocalDateTime.ofInstant(instant, zone);
    }

    public static Date now(){
        return new Date();
    }

    public static void main(String[] args) {
       // System.out.print(plusSeconds(new Date(), 3600));
//        System.out.println(StrUtil.join(":", "1","2","3"));
        System.out.println(DateUtil.formatDate(new Date()));
//        System.out.println(formatDate4("2022120100"));
//        System.out.println(formatDate4("2022120123"));
//        System.out.println(31 * 24 * 60 * 60 * 1000L);
//        System.out.println(formatDateToDate(new Date()));
//        System.out.println(formatDate4("2022120123") - formatDate4("2022120100"));
    }
}
