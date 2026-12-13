package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * FastGram: yashirin chatlar — chatlar ro'yxati va papkalardan olib tashlanadi, yon menyudagi «Yashirin chatlar»
 * orqali telefon qulfi bilan ochiladi. Ro'yxat faqat shu telefonda.
 * shortcut: bildirishnomalar va o'qilmaganlar soni yashirilmaydi; kerak bo'lsa NotificationsController va filtr hisoblagichlari.
 */
public final class FastGramHidden {
    private static Set<String> cache;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fastgram_hidden", Context.MODE_PRIVATE);
    }

    private static synchronized Set<String> set() {
        if (cache == null) {
            cache = new HashSet<>(prefs().getStringSet("ids", new HashSet<>()));
        }
        return cache;
    }

    private static String key(int account, long dialogId) {
        return UserConfig.getInstance(account).getClientUserId() + ":" + dialogId;
    }

    public static boolean isHidden(int account, long dialogId) {
        Set<String> s = set();
        return !s.isEmpty() && s.contains(key(account, dialogId));
    }

    public static synchronized void setHidden(int account, long dialogId, boolean hidden) {
        Set<String> s = set();
        if (hidden) {
            s.add(key(account, dialogId));
        } else {
            s.remove(key(account, dialogId));
        }
        prefs().edit().putStringSet("ids", new HashSet<>(s)).apply();
        MessagesController mc = MessagesController.getInstance(account);
        mc.sortDialogs(null);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
    }

    public static String menuText(int account, long dialogId) {
        return isHidden(account, dialogId) ? "Yashirishni bekor qilish" : "Chatni yashirish";
    }

    /** Shu akkauntning yashirin chatlari (dialog id'lari). */
    public static synchronized ArrayList<Long> list(int account) {
        String prefix = UserConfig.getInstance(account).getClientUserId() + ":";
        ArrayList<Long> ids = new ArrayList<>();
        for (String k : set()) {
            if (k.startsWith(prefix)) {
                try {
                    ids.add(Long.parseLong(k.substring(prefix.length())));
                } catch (NumberFormatException ignore) {
                }
            }
        }
        return ids;
    }
}
