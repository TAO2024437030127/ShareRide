package com.example.shareride.util;

import java.util.Arrays;
import java.util.List;

public class CampusCatalog {
    public static final String SONGSHAN_LAKE="DGUT Songshan Lake Campus";
    public static final String GUANCHENG="DGUT Guancheng Campus";

    private static final List<String> SONGSHAN_LAKE_GATES=Arrays.asList("North Gate","Innovation Zone East Gate","West Gate","South Gate");
    private static final List<String> GUANCHENG_GATES=Arrays.asList("North Gate","South Gate");

    public static List<String> campuses() {
        return Arrays.asList(SONGSHAN_LAKE,GUANCHENG);
    }

    public static List<String> gates(String campus) {
        return GUANCHENG.equals(campus)?GUANCHENG_GATES:SONGSHAN_LAKE_GATES;
    }

    public static String buildFromPlace(String campus,String gate) {
        return campus+" - "+gate;
    }
}
