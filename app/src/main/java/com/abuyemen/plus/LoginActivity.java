package com.abuyemen.plus;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class LoginActivity extends AppCompatActivity {
    private Button btnGoogle, btnSendCode, btnVerify;
    private EditText phoneInput, codeInput;
    private ProgressBar progress;
    private TextView status;
    private String verificationId;

    private final ActivityResultLauncher<Intent> googleLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    String idToken = account.getIdToken();
                    if (idToken == null) {
                        showError(getString(R.string.login_failed, -1));
                        return;
                    }
                    signIn(GoogleAuthProvider.getCredential(idToken, null));
                } catch (ApiException e) {
                    if (e.getStatusCode() == 12501) {
                        showError(getString(R.string.login_cancelled));
                    } else {
                        showError(getString(R.string.login_failed, e.getStatusCode()));
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        btnGoogle = findViewById(R.id.btnGoogle);
        btnSendCode = findViewById(R.id.btnSendCode);
        btnVerify = findViewById(R.id.btnVerify);
        phoneInput = findViewById(R.id.phone);
        codeInput = findViewById(R.id.code);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);

        findViewById(R.id.linkPrivacy).setOnClickListener(v -> Privacy.show(this));

        // بدون google-services.json لا يُهيَّأ Firebase: نعرض رسالة بدل الانهيار
        if (FirebaseApp.getApps(this).isEmpty()) {
            btnGoogle.setEnabled(false);
            btnSendCode.setEnabled(false);
            btnVerify.setEnabled(false);
            showError(getString(R.string.firebase_missing));
            return;
        }

        btnGoogle.setOnClickListener(v -> {
            status.setVisibility(View.GONE);
            GoogleAuth.client(this).signOut().addOnCompleteListener(t ->
                    googleLauncher.launch(GoogleAuth.client(this).getSignInIntent()));
        });
        btnSendCode.setOnClickListener(v -> sendCode());
        btnVerify.setOnClickListener(v -> verifyCode());

        if (Fb.auth().getCurrentUser() != null) {
            afterSignIn();
        }
    }

    private void sendCode() {
        status.setVisibility(View.GONE);
        String phone = Fb.normalizePhone(phoneInput.getText().toString());
        if (phone == null) {
            showError(getString(R.string.phone_invalid));
            return;
        }
        setBusy(true);
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(Fb.auth())
                .setPhoneNumber(phone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(PhoneAuthCredential credential) {
                        signIn(credential);
                    }

                    @Override
                    public void onVerificationFailed(FirebaseException e) {
                        setBusy(false);
                        if (e instanceof FirebaseAuthInvalidCredentialsException) {
                            showError(getString(R.string.phone_invalid));
                        } else if (e instanceof FirebaseTooManyRequestsException) {
                            showError(getString(R.string.too_many_requests));
                        } else {
                            showError(getString(R.string.phone_send_failed) + "\n" + e.getLocalizedMessage());
                        }
                    }

                    @Override
                    public void onCodeSent(String id, PhoneAuthProvider.ForceResendingToken token) {
                        verificationId = id;
                        setBusy(false);
                        codeInput.setVisibility(View.VISIBLE);
                        btnVerify.setVisibility(View.VISIBLE);
                        codeInput.requestFocus();
                    }
                })
                .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void verifyCode() {
        status.setVisibility(View.GONE);
        String code = codeInput.getText().toString().trim();
        if (verificationId == null || code.length() < 4) {
            showError(getString(R.string.code_invalid));
            return;
        }
        signIn(PhoneAuthProvider.getCredential(verificationId, code));
    }

    private void signIn(AuthCredential credential) {
        setBusy(true);
        Fb.auth().signInWithCredential(credential).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) return;
            if (task.isSuccessful()) {
                afterSignIn();
            } else {
                setBusy(false);
                Exception e = task.getException();
                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                    showError(getString(R.string.code_invalid));
                } else {
                    showError(getString(R.string.network_error));
                }
            }
        });
    }

    /** بعد نجاح الدخول: نتأكد من وجود ملف المستخدم (الاسم) ثم ننتقل للرئيسية. */
    private void afterSignIn() {
        final FirebaseUser user = Fb.auth().getCurrentUser();
        if (user == null) return;
        setBusy(true);
        Fb.db().collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (isFinishing() || isDestroyed()) return;
                    String name = doc.exists() ? doc.getString("name") : null;
                    if (name != null && !name.isEmpty()) {
                        Session.saveName(this, name);
                        openMain();
                        return;
                    }
                    String display = user.getDisplayName();
                    if (display != null && !display.trim().isEmpty()) {
                        createProfile(user, display.trim());
                    } else {
                        askName(user);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    showError(getString(R.string.network_error));
                });
    }

    private void askName(final FirebaseUser user) {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, 0, pad, 0);
        box.addView(input);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.name_title)
                .setMessage(R.string.name_message)
                .setView(box)
                .setCancelable(false)
                .setPositiveButton(R.string.continue_label, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.length() < 2 || name.length() > 100) {
                input.setError(getString(R.string.name_invalid));
                return;
            }
            dialog.dismiss();
            createProfile(user, name);
        }));
        dialog.show();
    }

    private void createProfile(FirebaseUser user, String name) {
        String email = user.getEmail() == null ? "" : user.getEmail().toLowerCase(java.util.Locale.ROOT);
        String phone = user.getPhoneNumber() == null ? "" : user.getPhoneNumber();
        WriteBatch batch = Fb.db().batch();

        Map<String, Object> profile = new HashMap<>();
        profile.put("name", name);
        profile.put("email", email);
        profile.put("phone", phone);
        profile.put("createdAt", FieldValue.serverTimestamp());
        batch.set(Fb.db().collection("users").document(user.getUid()), profile);

        Map<String, Object> lookup = new HashMap<>();
        lookup.put("uid", user.getUid());
        lookup.put("name", name);
        if (!email.isEmpty() && user.isEmailVerified()) {
            batch.set(Fb.db().collection("lookup").document("email:" + email), lookup);
        }
        if (!phone.isEmpty()) {
            batch.set(Fb.db().collection("lookup").document("phone:" + phone), lookup);
        }

        setBusy(true);
        batch.commit().addOnSuccessListener(v -> {
            if (isFinishing() || isDestroyed()) return;
            Session.saveName(this, name);
            openMain();
        }).addOnFailureListener(e -> {
            if (isFinishing() || isDestroyed()) return;
            setBusy(false);
            showError(getString(R.string.network_error));
        });
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnGoogle.setEnabled(!busy);
        btnSendCode.setEnabled(!busy);
        btnVerify.setEnabled(!busy);
    }

    private void showError(String msg) {
        status.setText(msg);
        status.setVisibility(View.VISIBLE);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
