package com.example.shareride.net;

import android.content.Context;
import android.content.SharedPreferences;

public class CloudConfig {
    private static final String PREF_NAME="shareride_cloud";
    private static final String KEY_HOST="host";
    private static final String KEY_APP_ID="app_id";
    private static final String KEY_REST_KEY="rest_key";
    private static final String KEY_TABLE="table";
    private static final String KEY_VERSION="config_version";
    private static final int CONFIG_VERSION=2;

    public static final String DEFAULT_HOST="https://api.bmobcloud.com";
    public static final String DEFAULT_TABLE="ShareRideRide";
    public static final String DEFAULT_APP_ID="2a659d26054790bd5d05a6da655e4ecb";
    public static final String DEFAULT_REST_KEY="68e95d051fc2d13a89018d91930ad97f";
    public static final String[] FALLBACK_HOSTS={"https://api.codenow.cn"};

    private final SharedPreferences pref;

    public CloudConfig(Context context) {
        pref=context.getApplicationContext().getSharedPreferences(PREF_NAME,Context.MODE_PRIVATE);
        migrate();
    }

    /**
     * Older builds could persist a wrong or dead API domain, and every later request kept
     * failing because stored values win over the defaults. A version bump rewrites the
     * whole block once so upgraded installs always start from the working Bmob settings.
     */
    private void migrate() {
        if(pref.getInt(KEY_VERSION,0)==CONFIG_VERSION){
            return;
        }
        pref.edit()
                .putString(KEY_HOST,DEFAULT_HOST)
                .putString(KEY_APP_ID,DEFAULT_APP_ID)
                .putString(KEY_REST_KEY,DEFAULT_REST_KEY)
                .putString(KEY_TABLE,DEFAULT_TABLE)
                .putInt(KEY_VERSION,CONFIG_VERSION)
                .apply();
    }

    public void resetToDefaults() {
        pref.edit()
                .putString(KEY_HOST,DEFAULT_HOST)
                .putString(KEY_APP_ID,DEFAULT_APP_ID)
                .putString(KEY_REST_KEY,DEFAULT_REST_KEY)
                .putString(KEY_TABLE,DEFAULT_TABLE)
                .putInt(KEY_VERSION,CONFIG_VERSION)
                .apply();
    }

    public String getHost() {
        return read(KEY_HOST,DEFAULT_HOST);
    }

    public void setHost(String value) {
        write(KEY_HOST,value);
    }

    public String getAppId() {
        return read(KEY_APP_ID,DEFAULT_APP_ID);
    }

    public void setAppId(String value) {
        write(KEY_APP_ID,value);
    }

    public String getRestKey() {
        return read(KEY_REST_KEY,DEFAULT_REST_KEY);
    }

    public void setRestKey(String value) {
        write(KEY_REST_KEY,value);
    }

    public String getTable() {
        return read(KEY_TABLE,DEFAULT_TABLE);
    }

    public void setTable(String value) {
        write(KEY_TABLE,value);
    }

    public boolean isConfigured() {
        return !getAppId().isEmpty()&&!getRestKey().isEmpty();
    }

    /** Primary domain first, then mirrors, de-duplicated. */
    public String[] getHosts() {
        String primary=getHost();
        java.util.List<String> list=new java.util.ArrayList<>();
        list.add(primary);
        for(String host:FALLBACK_HOSTS){
            if(!host.equalsIgnoreCase(primary)){
                list.add(host);
            }
        }
        return list.toArray(new String[0]);
    }

    private String read(String key,String fallback) {
        String value=pref.getString(key,"");
        if(value==null||value.trim().isEmpty()){
            return fallback;
        }
        return value.trim();
    }

    private void write(String key,String value) {
        pref.edit().putString(key,value==null?"":value.trim()).apply();
    }
}
