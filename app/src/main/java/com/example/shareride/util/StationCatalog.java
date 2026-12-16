package com.example.shareride.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class StationCatalog {
    public static final String TYPE_RAILWAY="Railway";
    public static final String TYPE_INTERCITY="Intercity";
    public static final String TYPE_METRO="Metro";

    public static class Station {
        public final String name;
        public final String cn;
        public final String type;

        Station(String name,String cn,String type) {
            this.name=name;
            this.cn=cn;
            this.type=type;
        }
    }

    private static final List<Station> STATIONS=Arrays.asList(
            new Station("Changping Railway Station","常平站",TYPE_RAILWAY),
            new Station("Dongguan East Railway Station","东莞东站",TYPE_RAILWAY),
            new Station("Dongguan Railway Station","东莞站",TYPE_RAILWAY),
            new Station("Dongguan South Railway Station","东莞南站",TYPE_RAILWAY),
            new Station("Humen Railway Station","虎门站",TYPE_RAILWAY),
            new Station("Shilong Railway Station","石龙站",TYPE_RAILWAY),
            new Station("Zhangmutou Railway Station","樟木头站",TYPE_RAILWAY),
            new Station("Chang'an Station","长安站",TYPE_INTERCITY),
            new Station("Chang'an West Station","长安西站",TYPE_INTERCITY),
            new Station("Changping East Station","常平东站",TYPE_INTERCITY),
            new Station("Changping South Station","常平南站",TYPE_INTERCITY),
            new Station("Dalang Town Station","大朗镇站",TYPE_INTERCITY),
            new Station("Daojiao Station","道滘站",TYPE_INTERCITY),
            new Station("Dongcheng South Station","东城南站",TYPE_INTERCITY),
            new Station("Dongguan Port Station","东莞港站",TYPE_INTERCITY),
            new Station("Dongguan West Station","东莞西站",TYPE_INTERCITY),
            new Station("Hongmei Station","洪梅站",TYPE_INTERCITY),
            new Station("Houjie Station","厚街站",TYPE_INTERCITY),
            new Station("Humen East Station","虎门东站",TYPE_INTERCITY),
            new Station("Humen North Station","虎门北站",TYPE_INTERCITY),
            new Station("Liaobu Station","寮步站",TYPE_INTERCITY),
            new Station("Songshan Lake North Station","松山湖北站",TYPE_INTERCITY),
            new Station("Wangniudun Station","望牛墩站",TYPE_INTERCITY),
            new Station("Xiping West Station","西平西站",TYPE_INTERCITY),
            new Station("Yinping Station","银瓶站",TYPE_INTERCITY),
            new Station("Zhangmutou East Station","樟木头东站",TYPE_INTERCITY),
            new Station("Zhongtang Station","中堂站",TYPE_INTERCITY),
            new Station("Chashan Metro Station","茶山站",TYPE_METRO),
            new Station("Chenwu Metro Station","陈屋站",TYPE_METRO),
            new Station("Civic Center Metro Station","市民中心站",TYPE_METRO),
            new Station("Dongcheng Metro Station","东城站",TYPE_METRO),
            new Station("Dongguan Railway Station (Metro)","东莞火车站",TYPE_METRO),
            new Station("Exhibition Center Metro Station","展览中心站",TYPE_METRO),
            new Station("Gedi Metro Station","蛤地站",TYPE_METRO),
            new Station("Humen Railway Station (Metro)","虎门火车站",TYPE_METRO),
            new Station("Liaoxia Metro Station","寮厦站",TYPE_METRO),
            new Station("Liuhua Park Metro Station","榴花公园站",TYPE_METRO),
            new Station("Qifeng Park Metro Station","旗峰公园站",TYPE_METRO),
            new Station("Shanmei Metro Station","珊美站",TYPE_METRO),
            new Station("Tianbao Metro Station","天宝站",TYPE_METRO),
            new Station("Xiaqiao Metro Station","下桥站",TYPE_METRO),
            new Station("Xiping Metro Station","西平站",TYPE_METRO)
    );

    public static List<Station> all() {
        return STATIONS;
    }

    public static List<Station> search(String keyword) {
        if(keyword==null||keyword.trim().isEmpty()){
            return STATIONS;
        }
        String query=keyword.trim().toLowerCase();
        List<Station> result=new ArrayList<>();
        for(Station station:STATIONS){
            if(matches(station,query)){
                result.add(station);
            }
        }
        return result;
    }

    private static boolean matches(Station station,String query) {
        return station.name.toLowerCase().contains(query)
                ||station.cn.contains(query)
                ||station.type.toLowerCase().contains(query);
    }
}
