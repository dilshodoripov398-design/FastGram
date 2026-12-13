package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/** FastGram: xatcho'plar — muhim xabarlar ro'yxati, faqat shu telefonda. Har akkaunt uchun alohida JSON. */
public final class FastGramBookmarks {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fastgram_bookmarks", Context.MODE_PRIVATE);
    }

    private static String key(int account) {
        return String.valueOf(UserConfig.getInstance(account).getClientUserId());
    }

    /** Eng yangisi boshida: har element {d: dialogId, m: messageId, t: matn}. */
    public static synchronized JSONArray list(int account) {
        try {
            return new JSONArray(prefs().getString(key(account), "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static int indexOf(JSONArray a, long dialogId, int messageId) {
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && o.optLong("d") == dialogId && o.optInt("m") == messageId) {
                return i;
            }
        }
        return -1;
    }

    public static boolean has(int account, long dialogId, int messageId) {
        return indexOf(list(account), dialogId, messageId) >= 0;
    }

    /** Bor bo'lsa olib tashlaydi, yo'q bo'lsa boshiga qo'shadi. true — qo'shildi. */
    public static synchronized boolean toggle(int account, long dialogId, int messageId, CharSequence text) {
        JSONArray a = list(account);
        int i = indexOf(a, dialogId, messageId);
        JSONArray out = new JSONArray();
        boolean added = i < 0;
        try {
            if (added) {
                String t = text == null ? "" : text.toString().replace('\n', ' ');
                out.put(new JSONObject().put("d", dialogId).put("m", messageId).put("t", t.length() > 80 ? t.substring(0, 80) + "…" : t));
            }
            for (int k = 0; k < a.length(); k++) {
                if (k != i) {
                    out.put(a.get(k));
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
        prefs().edit().putString(key(account), out.toString()).apply();
        return added;
    }
}
