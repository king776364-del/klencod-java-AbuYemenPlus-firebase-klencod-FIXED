package com.abuyemen.plus;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior;

import java.util.List;
import java.util.Map;

public final class Models {
    private Models() {}

    private static long millis(DocumentSnapshot d, String field) {
        Timestamp t = d.getTimestamp(field, ServerTimestampBehavior.ESTIMATE);
        return t == null ? 0 : t.toDate().getTime();
    }

    public static final class Conv {
        public String id;
        public String otherUid;
        public String name;
        public String last;
        public String lastSender;
        public long ts;

        @SuppressWarnings("unchecked")
        public static Conv from(DocumentSnapshot d, String myUid) {
            Conv c = new Conv();
            c.id = d.getId();
            List<String> members = (List<String>) d.get("members");
            c.otherUid = "";
            if (members != null) {
                for (String m : members) if (!m.equals(myUid)) c.otherUid = m;
            }
            Map<String, Object> names = (Map<String, Object>) d.get("names");
            Object n = names == null ? null : names.get(c.otherUid);
            c.name = n == null ? "" : String.valueOf(n);
            String last = d.getString("lastMessage");
            c.last = last == null ? "" : last;
            String ls = d.getString("lastSender");
            c.lastSender = ls == null ? "" : ls;
            c.ts = millis(d, "updatedAt");
            return c;
        }
    }

    public static final class Msg {
        public String id;
        public String senderId;
        public String body;
        public long ts;

        public static Msg from(DocumentSnapshot d) {
            Msg m = new Msg();
            m.id = d.getId();
            String s = d.getString("senderId");
            m.senderId = s == null ? "" : s;
            String b = d.getString("body");
            m.body = b == null ? "" : b;
            m.ts = millis(d, "ts");
            return m;
        }
    }
}
