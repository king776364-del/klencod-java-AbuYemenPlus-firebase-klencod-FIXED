package com.abuyemen.plus;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.appcompat.app.AlertDialog;

public final class Privacy {
    private Privacy() {}

    /** يفتح صفحة الخصوصية إن كان رابطها مضبوطاً وإلا يعرض النص داخل التطبيق. */
    public static void show(Context c) {
        if (Config.hasPrivacyUrl()) {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Config.PRIVACY_URL)));
            return;
        }
        new AlertDialog.Builder(c)
                .setTitle(R.string.menu_privacy)
                .setMessage(R.string.privacy_text)
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}
