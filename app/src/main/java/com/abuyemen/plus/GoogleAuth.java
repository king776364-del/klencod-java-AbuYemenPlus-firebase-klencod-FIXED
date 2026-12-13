package com.abuyemen.plus;

import android.content.Context;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;

public final class GoogleAuth {
    private GoogleAuth() {}

    /** default_web_client_id يُولَّد تلقائياً من ملف google-services.json. */
    public static GoogleSignInClient client(Context c) {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(c.getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        return GoogleSignIn.getClient(c, gso);
    }
}
