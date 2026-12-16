package com.example.shareride.util;

import android.content.Context;
import android.content.SharedPreferences;

public class Session {
    private static final String PREF_NAME="shareride_session";
    private static final String KEY_USER_ID="user_id";

    private final SharedPreferences pref;

    public Session(Context context) {
        pref=context.getApplicationContext().getSharedPreferences(PREF_NAME,Context.MODE_PRIVATE);
    }

    public int getUserId() {
        return pref.getInt(KEY_USER_ID,0);
    }

    public void setUserId(int userId) {
        pref.edit().putInt(KEY_USER_ID,userId).apply();
    }

    public boolean isLogin() {
        return getUserId()>0;
    }

    public void clear() {
        pref.edit().clear().apply();
    }
}
