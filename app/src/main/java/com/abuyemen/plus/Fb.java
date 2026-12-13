package com.abuyemen.plus;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;
import java.util.regex.Pattern;

/** دوال مساعدة لـ Firebase. */
public final class Fb {
    private Fb() {}

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE = Pattern.compile("^\\+[1-9][0-9]{6,14}$");

    public static FirebaseAuth auth() { return FirebaseAuth.getInstance(); }
    public static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    public static String uid() {
        FirebaseUser u = auth().getCurrentUser();
        return u == null ? "" : u.getUid();
    }

    /** يعيد الرقم بصيغة دولية +9677XXXXXXXX أو null إن لم يكن صالحاً. */
    public static String normalizePhone(String raw) {
        if (raw == null) return null;
        String s = raw.replaceAll("[\\s\\-()]", "");
        if (s.startsWith("00")) s = "+" + s.substring(2);
        return PHONE.matcher(s).matches() ? s : null;
    }

    public static String normalizeEmail(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return EMAIL.matcher(s).matches() && s.length() <= 320 ? s : null;
    }

    /** مفتاح البحث عن مستخدم: email:... أو phone:... أو null إذا كان الإدخال غير صالح. */
    public static String lookupKey(String input) {
        if (input == null) return null;
        String t = input.trim();
        if (t.contains("@")) {
            String e = normalizeEmail(t);
            return e == null ? null : "email:" + e;
        }
        String p = normalizePhone(t);
        return p == null ? null : "phone:" + p;
    }

    /** معرّف المحادثة الثابت بين مستخدمين: الأصغر ثم الأكبر. */
    public static String convId(String a, String b) {
        return a.compareTo(b) < 0 ? a + "_" + b : b + "_" + a;
    }
}
