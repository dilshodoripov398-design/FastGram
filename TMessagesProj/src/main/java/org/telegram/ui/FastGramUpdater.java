package org.telegram.ui;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * FastGram: ilova ichida yangilanish. UPDATE_URL dagi update.json o'qiladi
 * ({"versionCode":..., "versionName":"...", "url":"https://...apk", "sha256":"...", "notes":"..."}),
 * APK yuklanadi, sha256 tekshiriladi va PackageInstaller orqali o'rnatiladi (eski ilova o'chirilmaydi, chatlar saqlanadi).
 * Birinchi marta tizim bir marta tasdiq so'raydi; shundan keyin FastGram o'zining o'rnatuvchisi bo'ladi va Android 12+ da
 * yangilanish fonda jim yuklanib, ilova yopilganda tasdiqsiz o'rnatiladi.
 */
public final class FastGramUpdater {
    private static final long CHECK_INTERVAL = 60 * 60 * 1000L;
    private static final long MAX_APK = 300L * 1024 * 1024;
    private static final String ACTION_STATUS = "uz.fastgram.UPDATE_STATUS";
    private static boolean busy, installing, receiverRegistered;

    public static final class Info {
        public final long versionCode;
        public final String versionName, url, sha256, notes;

        Info(long versionCode, String versionName, String url, String sha256, String notes) {
            this.versionCode = versionCode;
            this.versionName = versionName;
            this.url = url;
            this.sha256 = sha256;
            this.notes = notes;
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fastgram_update", Context.MODE_PRIVATE);
    }

    private static long currentVersion() {
        try {
            Context c = ApplicationLoader.applicationContext;
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }

    private static File apkFile() {
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "cache");
        dir.mkdirs();
        return new File(dir, "fastgram-update.apk");
    }

    private static String installerOfRecord(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                return c.getPackageManager().getInstallSourceInfo(c.getPackageName()).getInstallingPackageName();
            }
            return c.getPackageManager().getInstallerPackageName(c.getPackageName());
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean canSilent() {
        Context c = ApplicationLoader.applicationContext;
        boolean allowed = Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
        return FastGramUpdatePolicy.canUpdateSilently(Build.VERSION.SDK_INT, installerOfRecord(c), c.getPackageName(), allowed, prefs().getBoolean("silent_failed", false));
    }

    public static void check(Activity activity, boolean force) {
        final String endpoint = BuildConfig.UPDATE_URL;
        if (busy || activity == null || endpoint == null || !endpoint.startsWith("https://")) {
            return;
        }
        announceUpdated(activity);
        refreshConfig();
        if (ApplicationLoader.isPlayBuild()) {
            return; // Play yangilanishni o'zi beradi
        }
        final long now = System.currentTimeMillis();
        if (!force && now - prefs().getLong("last_check", 0) < CHECK_INTERVAL) {
            return;
        }
        busy = true;
        Utilities.globalQueue.postRunnable(() -> {
            Info info = null;
            boolean ok = false;
            try {
                info = fetch(endpoint);
                prefs().edit().putLong("last_check", now).apply();
                ok = true;
            } catch (Exception e) {
                FileLog.e(e);
            }
            final Info result = info;
            final boolean fetched = ok;
            AndroidUtilities.runOnUIThread(() -> {
                busy = false;
                if (result != null) {  // chatlar tepasidagi banner uchun
                    prefs().edit().putLong("avail_version", result.versionCode).putString("avail_name", result.versionName).apply();
                    if (onConfig != null) onConfig.run();
                }
                if (result == null) {
                    if (force) {
                        Toast.makeText(activity, fetched ? "FastGram'ning eng so'nggi versiyasi o'rnatilgan" : "Tekshirib bo'lmadi — internetni tekshiring", Toast.LENGTH_SHORT).show();
                    }
                } else if (!force && canSilent()) {
                    downloadQuietly(result);
                } else {
                    offer(activity, result);
                }
            });
        });
    }

    /** Jim yangilangandan keyingi birinchi ochilishda qisqa xabar. */
    private static void announceUpdated(Activity activity) {
        long done = prefs().getLong("ready_version", 0);
        if (done != 0 && done <= currentVersion()) {
            String name = prefs().getString("ready_name", "");
            prefs().edit().remove("ready_version").remove("ready_sha").remove("ready_name").apply();
            apkFile().delete();
            Toast.makeText(activity, "FastGram " + name + " ga yangilandi", Toast.LENGTH_LONG).show();
        }
    }

    /** Tasodifiy anonim qurilma raqami: faqat «nechta qurilma faol» statistikasi uchun; akkaunt/raqam bilan bog'lanmaydi. */
    private static String deviceId() {
        String id = prefs().getString("anon_id", null);
        if (id == null) {
            id = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            prefs().edit().putString("anon_id", id).apply();
        }
        return id;
    }

    private static JSONObject readJson(String endpoint) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(endpoint + (endpoint.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis() + "&d=" + deviceId()).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        c.setUseCaches(false);
        try (InputStream in = c.getInputStream()) {
            if (c.getResponseCode() != 200) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 64 * 1024) {
                    return null;
                }
            }
            return new JSONObject(out.toString("UTF-8"));
        } finally {
            c.disconnect();
        }
    }

    /** Admin panel yozadigan config.json dagi Telegram kanal nomi; bo'sh bo'lsa tugma chiqmaydi. */
    public static String channel() {
        return prefs().getString("channel", "");
    }

    /** Admin e'loni: {matn, havola} yoki null (yo'q, yopilgan yoki muddati o'tgan). */
    public static String[] notice() {
        return notice(false);
    }

    /** ignoreClosed: ✕ bosilgan bo'lsa ham qaytaradi (kanal reklamasi uchun). */
    public static String[] notice(boolean ignoreClosed) {
        android.content.SharedPreferences p = prefs();
        long id = p.getLong("notice_id", 0);
        String text = p.getString("notice_text", "");
        String until = p.getString("notice_until", "");
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
        if (id == 0 || text.isEmpty() || (!ignoreClosed && id == p.getLong("notice_closed", 0) && System.currentTimeMillis() - p.getLong("notice_closed_at", 0) < 3 * 86400_000L) || (!until.isEmpty() && today.compareTo(until) > 0)) {
            return null;
        }
        return new String[]{text, p.getString("notice_url", "")};
    }

    /** Chatlar ro'yxati tepasidagi «yangi versiya» banneri: {sarlavha, matn} yoki null. */
    public static String[] availableBanner() {
        long v = prefs().getLong("avail_version", 0);
        if (ApplicationLoader.isPlayBuild() || v <= currentVersion() || v == prefs().getLong("avail_closed", 0)) {
            return null;
        }
        return new String[]{"🚀 FastGram " + prefs().getString("avail_name", "") + " chiqdi", "Yangilash uchun bosing — chatlaringiz saqlanadi."};
    }

    public static void dismissBanner() {
        prefs().edit().putLong("avail_closed", prefs().getLong("avail_version", 0)).apply();
    }

    public static void dismissNotice() {
        prefs().edit().putLong("notice_closed", prefs().getLong("notice_id", 0)).putLong("notice_closed_at", System.currentTimeMillis()).apply(); // 3 kundan keyin yana chiqadi
    }

    /** config.json ni soatiga ko'pi bilan bir marta oladi (update.json bilan bir papkada). */
    public static Runnable onConfig; // DialogsActivity qo'yadi

    public static void refreshConfig() {
        final String endpoint = BuildConfig.UPDATE_URL;
        final long now = System.currentTimeMillis();
        if (endpoint == null || !endpoint.endsWith("/update.json") || now - prefs().getLong("config_check", 0) < 10 * 60 * 1000L) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                JSONObject j = readJson(endpoint.substring(0, endpoint.length() - "update.json".length()) + "config.json");
                if (j != null) {
                    String ch = j.optString("channel", "").trim().replaceFirst("^@", "");
                    JSONObject n = j.optJSONObject("notice");
                    String text = n != null ? n.optString("text", "").trim() : "";
                    String url = n != null ? n.optString("url", "").trim() : "";
                    prefs().edit()
                            .putLong("config_check", now) // faqat muvaffaqiyatda: tarmoq bo'lmasa keyingi ochilishda qayta urinadi
                            .putString("channel", ch.matches("[A-Za-z0-9_]{5,32}") ? ch : "")
                            .putLong("notice_id", n != null ? n.optLong("id", 0) : 0)
                            .putString("notice_text", text.length() > 300 ? text.substring(0, 300) : text)
                            .putString("notice_url", url.matches("https://[^\\s<>\"'\\\\]{4,200}") ? url : "")
                            .putString("notice_until", n != null ? n.optString("until", "") : "")
                            .apply();
                    final Runnable r = onConfig;
                    if (r != null) AndroidUtilities.runOnUIThread(r); // chatlar tepasidagi banner darhol yangilansin
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private static Info fetch(String endpoint) throws Exception {
        JSONObject j = readJson(endpoint);
        if (j == null) {
            return null;
        }
        Info info = new Info(j.optLong("versionCode"), j.optString("versionName", ""), j.optString("url"), j.optString("sha256").toLowerCase(), j.optString("notes", ""));
        return FastGramUpdatePolicy.isAcceptable(info.versionCode, currentVersion(), info.url, info.sha256) ? info : null;
    }

    private static void offer(Activity activity, Info info) {
        if (activity.isFinishing()) {
            return;
        }
        String message = info.notes.isEmpty() ? "Yangi imkoniyatlar va tuzatishlar." : info.notes;
        new AlertDialog.Builder(activity)
                .setTitle("FastGram " + info.versionName + " chiqdi")
                .setMessage(message + "\n\nIlova o'chirilmaydi, chatlaringiz saqlanadi.")
                .setPositiveButton("Yangilash", (d, w) -> download(activity, info))
                .setNegativeButton("Keyinroq", null)
                .show();
    }

    /** APK ni yuklab, sha256 ni tekshiradi (fon oqimida chaqiriladi). Tayyor fayl bo'lsa qayta yuklamaydi. */
    private static boolean fetchApk(Info info, Utilities.Callback<String> progress) {
        final File file = apkFile();
        if (file.exists() && info.sha256.equals(sha256(file))) {
            return true;
        }
        File part = new File(file.getPath() + ".part");
        boolean ok = false;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(info.url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            long total = c.getContentLengthLong();
            if (total > MAX_APK) {
                throw new Exception("APK juda katta: " + total);
            }
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                byte[] buf = new byte[64 * 1024];
                long done = 0;
                int n, lastPercent = -1;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    md.update(buf, 0, n);
                    done += n;
                    if (done > MAX_APK) {
                        throw new Exception("APK juda katta");
                    }
                    int percent = total > 0 ? (int) (done * 100 / total) : -1;
                    if (progress != null && percent != lastPercent) {
                        lastPercent = percent;
                        progress.run(percent >= 0 ? percent + "%" : (done / 1024 / 1024) + " MB");
                    }
                }
            } finally {
                c.disconnect();
            }
            // buzilgan yoki almashtirilgan fayl o'rnatilmaydi
            ok = info.sha256.equals(hex(md.digest())) && part.renameTo(file);
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (!ok) {
            part.delete();
        }
        return ok;
    }

    private static void downloadQuietly(Info info) {
        busy = true;
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = fetchApk(info, null);
            SharedPreferences.Editor e = prefs().edit();
            if (ok) {
                e.putLong("ready_version", info.versionCode).putString("ready_sha", info.sha256).putString("ready_name", info.versionName);
            } else {
                e.putLong("last_check", 0); // keyingi ochilishda qayta urinadi
            }
            e.apply();
            AndroidUtilities.runOnUIThread(() -> busy = false);
        });
    }

    /** LaunchActivity.onStop: tayyor yangilanish bo'lsa, ilova ko'rinmay turganda tasdiqsiz o'rnatiladi. */
    public static void onAppBackground() {
        final long ready = prefs().getLong("ready_version", 0);
        final String sha = prefs().getString("ready_sha", null);
        if (installing || busy || ready <= currentVersion() || sha == null || !canSilent()) {
            return;
        }
        installing = true;
        Utilities.globalQueue.postRunnable(() -> {
            File file = apkFile();
            if (!sha.equals(sha256(file)) || !installSession(ApplicationLoader.applicationContext, file, true)) {
                prefs().edit().remove("ready_version").remove("ready_sha").putLong("last_check", 0).apply();
            }
            installing = false;
        });
    }

    private static void download(Activity activity, Info info) {
        final AlertDialog progress = new AlertDialog.Builder(activity).setTitle("FastGram yuklanmoqda").setMessage("0%").create();
        progress.setCanceledOnTouchOutside(false);
        progress.show();
        busy = true;
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = fetchApk(info, text -> AndroidUtilities.runOnUIThread(() -> progress.setMessage(text)));
            AndroidUtilities.runOnUIThread(() -> {
                busy = false;
                try {
                    progress.dismiss();
                } catch (Exception ignore) {
                }
                if (ok) {
                    install(activity, apkFile());
                } else {
                    Toast.makeText(activity, "Yuklab bo'lmadi. Internetni tekshirib, keyinroq urinib ko'ring.", Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private static void install(Activity activity, File file) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, "FastGram'ga ilova o'rnatishga ruxsat bering, so'ng qaytib «Yangilash»ni bosing", Toast.LENGTH_LONG).show();
            prefs().edit().putLong("last_check", 0).apply();
            activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName())));
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            if (!installSession(activity.getApplicationContext(), file, false)) {
                AndroidUtilities.runOnUIThread(() -> installWithIntent(activity, file));
            }
        });
    }

    /** Eski usul (zaxira): tizim o'rnatuvchisini ochadi, har safar tasdiq so'raydi. */
    private static void installWithIntent(Activity activity, File file) {
        try {
            Uri uri = FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** PackageInstaller sessiyasi: o'rnatgach FastGram o'zining o'rnatuvchisi bo'ladi, keyingi safar tasdiqsiz yangilay oladi. */
    private static boolean installSession(Context context, File file, boolean silent) {
        Context app = context.getApplicationContext();
        try {
            ensureReceiver(app);
            PackageInstaller installer = app.getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(app.getPackageName());
            params.setSize(file.length());
            if (Build.VERSION.SDK_INT >= 31) {
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
            }
            int id = installer.createSession(params);
            try (PackageInstaller.Session session = installer.openSession(id)) {
                try (InputStream in = new FileInputStream(file); OutputStream out = session.openWrite("base.apk", 0, file.length())) {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                    session.fsync(out);
                }
                Intent status = new Intent(ACTION_STATUS).setPackage(app.getPackageName()).putExtra("silent", silent);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                session.commit(PendingIntent.getBroadcast(app, id, status, flags).getIntentSender());
            }
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    private static synchronized void ensureReceiver(Context app) {
        if (receiverRegistered) {
            return;
        }
        receiverRegistered = true;
        ContextCompat.registerReceiver(app, new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
                boolean silent = intent.getBooleanExtra("silent", false);
                if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    if (silent) {
                        // tizim baribir tasdiq so'radi: fonda oyna ochmaymiz, keyingi safar oddiy «Yangilash» oynasi chiqadi
                        prefs().edit().putBoolean("silent_failed", true).putLong("last_check", 0).apply();
                        return;
                    }
                    Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (confirm != null) {
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            c.startActivity(confirm);
                        } catch (Exception e) {
                            FileLog.e(e);
                        }
                    }
                } else if (status != PackageInstaller.STATUS_SUCCESS) {
                    FileLog.e("FastGram update failed: " + status + " " + intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
                    SharedPreferences.Editor e = prefs().edit().putLong("last_check", 0);
                    if (silent) {
                        e.putBoolean("silent_failed", true);
                    }
                    e.apply();
                }
            }
        }, new IntentFilter(ACTION_STATUS), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    private static String sha256(File f) {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            return hex(md.digest());
        } catch (Exception e) {
            return "";
        }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) {
            s.append(String.format("%02x", x));
        }
        return s.toString();
    }
}
