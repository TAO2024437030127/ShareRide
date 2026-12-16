package com.example.shareride.util;

public class Validator {
    public static boolean isBlank(String value) {
        return value==null||value.trim().isEmpty();
    }

    public static boolean isStudentId(String value) {
        return value!=null&&value.matches("\\d{13}");
    }

    public static boolean isPhone(String value) {
        return value!=null&&value.matches("1\\d{10}");
    }

    public static boolean isDate(String value) {
        if(value==null){
            return false;
        }
        String text=value.trim();
        if(!text.matches("\\d{4}-\\d{2}-\\d{2}")){
            return false;
        }
        int month=Integer.parseInt(text.substring(5,7));
        int day=Integer.parseInt(text.substring(8,10));
        return month>=1&&month<=12&&day>=1&&day<=31;
    }

    public static String maskStudentId(String studentId) {
        if(isBlank(studentId)){
            return "";
        }
        String text=studentId.trim();
        if(text.length()<=8){
            return text;
        }
        StringBuilder builder=new StringBuilder();
        builder.append(text,0,4);
        for(int i=4;i<text.length()-4;i++){
            builder.append('*');
        }
        builder.append(text.substring(text.length()-4));
        return builder.toString();
    }

    public static int toInt(String value,int defaultValue) {
        if(isBlank(value)){
            return defaultValue;
        }
        try{
            return Integer.parseInt(value.trim());
        }catch(Exception e){
            return defaultValue;
        }
    }
}
