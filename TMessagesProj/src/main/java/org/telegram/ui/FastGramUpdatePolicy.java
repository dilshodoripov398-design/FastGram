package org.telegram.ui;

/** FastGram yangilanishi uchun Android'ga bog'liq bo'lmagan qarorlar (Tools/test_update_policy.sh bilan tekshiriladi). */
public final class FastGramUpdatePolicy {

    private FastGramUpdatePolicy() {
    }

    /** Server javobi ishonchli va yangiroq bo'lsagina true. */
    public static boolean isAcceptable(long versionCode, long current, String url, String sha256) {
        return versionCode > current
                && url != null && url.startsWith("https://") && url.length() < 2048
                && sha256 != null && sha256.matches("[0-9a-f]{64}");
    }

    /**
     * Android 12+ (API 31) da ilova o'zini o'zi o'rnatgan bo'lsa (installer of record o'zi), yangilanishni
     * foydalanuvchi tasdig'isiz o'rnata oladi. Birinchi marta (adb, brauzer, Telegram fayli) baribir tasdiq so'raladi.
     */
    public static boolean canUpdateSilently(int sdk, String installerOfRecord, String selfPackage, boolean installAllowed, boolean silentFailedBefore) {
        return sdk >= 31 && installAllowed && !silentFailedBefore
                && selfPackage != null && selfPackage.equals(installerOfRecord);
    }
}
