package com.example.shareride.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class TimeUtil {
    private static final String NOW_PATTERN="yyyy-MM-dd HH:mm";
    private static final String DATE_PATTERN="yyyy-MM-dd";

    public static String now() {
        return new SimpleDateFormat(NOW_PATTERN,Locale.CHINA).format(new Date());
    }

    public static String formatDate(Date date) {
        return new SimpleDateFormat(DATE_PATTERN,Locale.CHINA).format(date);
    }

    public static String formatTime(int hour,int minute) {
        return String.format(Locale.CHINA,"%02d:%02d",hour,minute);
    }

    public static Date parseDate(String text) {
        if(text==null){
            return null;
        }
        try{
            SimpleDateFormat format=new SimpleDateFormat(DATE_PATTERN,Locale.CHINA);
            format.setLenient(false);
            return format.parse(text.trim());
        }catch(ParseException e){
            return null;
        }
    }

    public static long earliestDateMillis(int daysAhead) {
        Calendar calendar=Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH,daysAhead);
        calendar.set(Calendar.HOUR_OF_DAY,0);
        calendar.set(Calendar.MINUTE,0);
        calendar.set(Calendar.SECOND,0);
        calendar.set(Calendar.MILLISECOND,0);
        return calendar.getTimeInMillis();
    }
}
