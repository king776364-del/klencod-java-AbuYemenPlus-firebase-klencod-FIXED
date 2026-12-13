package com.abuyemen.plus;

import android.content.Context;
import android.content.SharedPreferences;

/** تخزين اسم المستخدم محلياً (حالة الدخول نفسها يديرها Firebase Auth). */
public final class Session {
    private Session() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public static void saveName(Context c, String name) { prefs(c).edit().putString("name", name).apply(); }
    public static String name(Context c) { return prefs(c).getString("name", ""); }
    public static void clear(Context c) { prefs(c).edit().clear().apply(); }
}
