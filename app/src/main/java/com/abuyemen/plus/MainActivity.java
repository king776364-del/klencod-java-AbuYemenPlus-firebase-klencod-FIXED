package com.abuyemen.plus;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private final List<Models.Conv> items = new ArrayList<>();
    private ConvAdapter adapter;
    private TextView empty;
    private TextView status;
    private ListenerRegistration registration;
    private String myUid = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Fb.auth().getCurrentUser() == null) {
            goLogin();
            return;
        }
        myUid = Fb.uid();
        setContentView(R.layout.activity_main);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setTitle(R.string.app_name);

        empty = findViewById(R.id.empty);
        status = findViewById(R.id.status);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ConvAdapter();
        list.setAdapter(adapter);

        findViewById(R.id.btnNew).setOnClickListener(v -> askContact());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter == null) return;
        registration = Fb.db().collection("conversations")
                .whereArrayContains("members", myUid)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) {
                        status.setText(R.string.network_error);
                        status.setVisibility(View.VISIBLE);
                        return;
                    }
                    status.setVisibility(View.GONE);
                    items.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        items.add(Models.Conv.from(d, myUid));
                    }
                    Collections.sort(items, new Comparator<Models.Conv>() {
                        @Override public int compare(Models.Conv a, Models.Conv b) {
                            return Long.compare(b.ts, a.ts);
                        }
                    });
                    adapter.notifyDataSetChanged();
                    empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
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

    private void askContact() {
        final EditText input = new EditText(this);
        input.setHint(R.string.contact_hint);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, 0, pad, 0);
        box.addView(input);
        new AlertDialog.Builder(this)
                .setTitle(R.string.new_chat_title)
                .setMessage(R.string.new_chat_message)
                .setView(box)
                .setPositiveButton(R.string.start, (d, w) -> startChat(input.getText().toString()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void startChat(String contact) {
        final String key = Fb.lookupKey(contact);
        if (key == null) {
            Toast.makeText(this, R.string.contact_invalid, Toast.LENGTH_LONG).show();
            return;
        }
        Fb.db().collection("lookup").document(key).get().addOnSuccessListener(doc -> {
            if (isFinishing() || isDestroyed()) return;
            String otherUid = doc.exists() ? doc.getString("uid") : null;
            if (otherUid == null || otherUid.isEmpty()) {
                Toast.makeText(this, R.string.contact_not_found, Toast.LENGTH_LONG).show();
                return;
            }
            if (otherUid.equals(myUid)) {
                Toast.makeText(this, R.string.contact_self, Toast.LENGTH_LONG).show();
                return;
            }
            String otherName = doc.getString("name");
            ensureConversation(otherUid, otherName == null ? "" : otherName);
        }).addOnFailureListener(e -> Toast.makeText(this, R.string.network_error, Toast.LENGTH_LONG).show());
    }

    private void ensureConversation(final String otherUid, final String otherName) {
        final String convId = Fb.convId(myUid, otherUid);
        final DocumentReference ref = Fb.db().collection("conversations").document(convId);
        ref.get().addOnSuccessListener(doc -> {
            if (isFinishing() || isDestroyed()) return;
            if (doc.exists()) {
                openChat(convId, otherName);
                return;
            }
            String a = myUid.compareTo(otherUid) < 0 ? myUid : otherUid;
            String b = myUid.compareTo(otherUid) < 0 ? otherUid : myUid;
            List<String> members = new ArrayList<>();
            members.add(a);
            members.add(b);
            Map<String, Object> names = new HashMap<>();
            names.put(myUid, Session.name(this));
            names.put(otherUid, otherName);
            Map<String, Object> data = new HashMap<>();
            data.put("members", members);
            data.put("names", names);
            data.put("lastMessage", "");
            data.put("lastSender", "");
            data.put("updatedAt", FieldValue.serverTimestamp());
            ref.set(data).addOnSuccessListener(v -> {
                if (!isFinishing() && !isDestroyed()) openChat(convId, otherName);
            }).addOnFailureListener(e -> Toast.makeText(this, R.string.network_error, Toast.LENGTH_LONG).show());
        }).addOnFailureListener(e -> Toast.makeText(this, R.string.network_error, Toast.LENGTH_LONG).show());
    }

    private void openChat(String id, String name) {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra(ChatActivity.EXTRA_ID, id);
        i.putExtra(ChatActivity.EXTRA_NAME, name);
        startActivity(i);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_privacy) {
            Privacy.show(this);
            return true;
        } else if (id == R.id.action_signout) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.signout_confirm)
                    .setPositiveButton(R.string.yes, (d, w) -> signOut())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        } else if (id == R.id.action_delete) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_confirm_title)
                    .setMessage(R.string.delete_confirm_message)
                    .setPositiveButton(R.string.delete, (d, w) -> deleteAccount())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void signOut() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
        Fb.auth().signOut();
        GoogleAuth.client(this).signOut();
        Session.clear(this);
        goLogin();
    }

    // ---- حذف الحساب: المحادثات ← بيانات المستخدم ← حساب Firebase ----

    private ProgressDialog deleting;

    private void deleteAccount() {
        final FirebaseUser user = Fb.auth().getCurrentUser();
        if (user == null) return;
        deleting = new ProgressDialog(this);
        deleting.setMessage(getString(R.string.deleting));
        deleting.setCancelable(false);
        deleting.show();
        if (registration != null) {
            registration.remove();
            registration = null;
        }
        final OnFailureListener fail = e -> deleteFailed(getString(R.string.network_error));
        Fb.db().collection("conversations").whereArrayContains("members", myUid).get()
                .addOnSuccessListener((QuerySnapshot snap) -> {
                    final List<DocumentReference> convs = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) convs.add(d.getReference());
                    deleteConversations(convs, 0, user, fail);
                })
                .addOnFailureListener(fail);
    }

    private void deleteConversations(final List<DocumentReference> convs, final int index,
                                     final FirebaseUser user, final OnFailureListener fail) {
        if (index >= convs.size()) {
            deleteUserData(user, fail);
            return;
        }
        deleteMessages(convs.get(index), () -> deleteConversations(convs, index + 1, user, fail), fail);
    }

    private void deleteMessages(final DocumentReference conv, final Runnable next, final OnFailureListener fail) {
        conv.collection("messages").limit(400).get().addOnSuccessListener(snap -> {
            if (snap.isEmpty()) {
                conv.delete().addOnSuccessListener(v -> next.run()).addOnFailureListener(fail);
                return;
            }
            WriteBatch batch = Fb.db().batch();
            for (DocumentSnapshot d : snap.getDocuments()) batch.delete(d.getReference());
            batch.commit().addOnSuccessListener(v -> deleteMessages(conv, next, fail)).addOnFailureListener(fail);
        }).addOnFailureListener(fail);
    }

    private void deleteUserData(final FirebaseUser user, final OnFailureListener fail) {
        WriteBatch batch = Fb.db().batch();
        String email = user.getEmail() == null ? "" : user.getEmail().toLowerCase(java.util.Locale.ROOT);
        String phone = user.getPhoneNumber() == null ? "" : user.getPhoneNumber();
        if (!email.isEmpty() && user.isEmailVerified()) {
            batch.delete(Fb.db().collection("lookup").document("email:" + email));
        }
        if (!phone.isEmpty()) {
            batch.delete(Fb.db().collection("lookup").document("phone:" + phone));
        }
        batch.delete(Fb.db().collection("users").document(user.getUid()));
        batch.commit().addOnSuccessListener(v ->
                user.delete().addOnSuccessListener(x -> {
                    if (deleting != null) deleting.dismiss();
                    Fb.auth().signOut();
                    GoogleAuth.client(this).signOut();
                    Session.clear(this);
                    goLogin();
                }).addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthRecentLoginRequiredException) {
                        deleteFailed(getString(R.string.delete_relogin));
                    } else {
                        deleteFailed(getString(R.string.network_error));
                    }
                })
        ).addOnFailureListener(fail);
    }

    private void deleteFailed(String message) {
        if (deleting != null) deleting.dismiss();
        if (isFinishing() || isDestroyed()) return;
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        onStop();
        onStart();
    }

    private void goLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private class ConvAdapter extends RecyclerView.Adapter<ConvAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            final TextView avatar, name, last, time;
            VH(View v) {
                super(v);
                avatar = v.findViewById(R.id.avatar);
                name = v.findViewById(R.id.name);
                last = v.findViewById(R.id.last);
                time = v.findViewById(R.id.time);
            }
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            final Models.Conv c = items.get(position);
            h.avatar.setText(Fmt.initial(c.name));
            h.name.setText(c.name);
            String last = c.last;
            if (!last.isEmpty() && c.lastSender.equals(myUid)) {
                last = getString(R.string.you_prefix) + last;
            }
            h.last.setText(last.replace('\n', ' '));
            h.time.setText(c.last.isEmpty() ? "" : Fmt.time(c.ts));
            h.itemView.setOnClickListener(v -> openChat(c.id, c.name));
        }

        @Override
        public int getItemCount() { return items.size(); }
    }
}