package com.abuyemen.plus;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class Fmt {
    private Fmt() {}

    /** وقت اليوم بصيغة HH:mm وإلا اليوم/الشهر. */
    public static String time(long ts) {
        if (ts <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(ts);
        boolean sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
        SimpleDateFormat f = new SimpleDateFormat(sameDay ? "HH:mm" : "dd/MM", Locale.getDefault());
        return f.format(new Date(ts));
    }

    public static String initial(String name) {
        if (name == null) return "?";
        String t = name.trim();
        if (t.isEmpty()) return "?";
        return new String(Character.toChars(t.codePointAt(0))).toUpperCase(Locale.getDefault());
    }
}
