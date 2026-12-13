package com.abuyemen.plus;

/** إعدادات اختيارية. */
public final class Config {
    private Config() {}

    /** رابط صفحة سياسة الخصوصية بعد نشرها (مطلوب لـ Google Play). اتركه كما هو أثناء التجربة. */
    public static final String PRIVACY_URL = "https://YOUR-PRIVACY-PAGE";

    public static boolean hasPrivacyUrl() {
        return PRIVACY_URL.startsWith("https://") && !PRIVACY_URL.contains("YOUR-PRIVACY-PAGE");
    }
}
