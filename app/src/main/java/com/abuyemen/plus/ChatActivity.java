package com.abuyemen.plus;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "conversation_id";
    public static final String EXTRA_NAME = "conversation_name";

    private String convId;
    private String myUid;
    private final List<Models.Msg> msgs = new ArrayList<>();
    private MsgAdapter adapter;
    private RecyclerView recycler;
    private EditText input;
    private ListenerRegistration registration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        convId = getIntent().getStringExtra(EXTRA_ID);
        myUid = Fb.uid();
        if (convId == null || convId.isEmpty() || myUid.isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_chat);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        setTitle(name == null || name.isEmpty() ? getString(R.string.app_name) : name);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        recycler = findViewById(R.id.messages);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        recycler.setLayoutManager(lm);
        adapter = new MsgAdapter();
        recycler.setAdapter(adapter);

        input = findViewById(R.id.input);
        findViewById(R.id.btnSend).setOnClickListener(v -> send());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter == null) return;
        registration = Fb.db().collection("conversations").document(convId).collection("messages")
                .orderBy("ts", Query.Direction.ASCENDING)
                .limitToLast(100)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) {
                        if (!isFinishing()) {
                            Toast.makeText(this, R.string.chat_unavailable, Toast.LENGTH_LONG).show();
                            finish();
                        }
                        return;
                    }
                    int before = msgs.size();
                    msgs.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) msgs.add(Models.Msg.from(d));
                    adapter.notifyDataSetChanged();
                    if (!msgs.isEmpty() && msgs.size() != before) recycler.scrollToPosition(msgs.size() - 1);
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void send() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        if (text.length() > 4000) {
            Toast.makeText(this, R.string.message_too_long, Toast.LENGTH_SHORT).show();
            return;
        }
        input.setText("");
        DocumentReference conv = Fb.db().collection("conversations").document(convId);
        DocumentReference msg = conv.collection("messages").document();

        Map<String, Object> m = new HashMap<>();
        m.put("senderId", myUid);
        m.put("body", text);
        m.put("ts", FieldValue.serverTimestamp());

        Map<String, Object> upd = new HashMap<>();
        upd.put("lastMessage", text.length() > 200 ? text.substring(0, 200) : text);
        upd.put("lastSender", myUid);
        upd.put("updatedAt", FieldValue.serverTimestamp());

        WriteBatch batch = Fb.db().batch();
        batch.set(msg, m);
        batch.update(conv, upd);
        batch.commit().addOnFailureListener(e ->
                Toast.makeText(this, R.string.send_failed, Toast.LENGTH_LONG).show());
    }

    private class MsgAdapter extends RecyclerView.Adapter<MsgAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            final LinearLayout bubble;
            final TextView body, time;
            VH(View v) {
                super(v);
                bubble = v.findViewById(R.id.bubble);
                body = v.findViewById(R.id.body);
                time = v.findViewById(R.id.time);
            }
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            Models.Msg m = msgs.get(position);
            boolean mine = m.senderId.equals(myUid);
            h.body.setText(m.body);
            h.time.setText(Fmt.time(m.ts));
            h.bubble.setBackgroundResource(mine ? R.drawable.bg_bubble_mine : R.drawable.bg_bubble_other);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) h.bubble.getLayoutParams();
            lp.gravity = mine ? Gravity.RIGHT : Gravity.LEFT;
            h.bubble.setLayoutParams(lp);
            h.body.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.78f));
        }

        @Override
        public int getItemCount() { return msgs.size(); }
    }
}
