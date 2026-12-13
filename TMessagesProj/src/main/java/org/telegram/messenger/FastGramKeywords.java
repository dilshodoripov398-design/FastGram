package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Locale;

/** FastGram: guruh va kanallarda belgilangan so'zli xabarlarni yashirish. So'zlar faqat shu telefonda saqlanadi. */
public final class FastGramKeywords {
    private static ArrayList<String> words;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fastgram_keywords", Context.MODE_PRIVATE);
    }

    public static String get() {
        return prefs().getString("words", "");
    }

    public static synchronized void set(String text) {
        prefs().edit().putString("words", text == null ? "" : text.trim()).apply();
        words = null;
    }

    private static synchronized ArrayList<String> words() {
        if (words == null) {
            words = new ArrayList<>();
            for (String w : get().split(",")) {
                w = w.trim().toLowerCase(Locale.ROOT);
                if (!w.isEmpty()) {
                    words.add(w);
                }
            }
        }
        return words;
    }

    public static final String HIDDEN = "🚫 Kalit so'z filtri: xabar yashirildi";

    /** Chatlar ro'yxati uchun: server cheklovi bo'lmasa, filtrga tushgan xabar o'rniga HIDDEN. */
    public static String reason(String serverReason, TLRPC.Message m) {
        return TextUtils.isEmpty(serverReason) && blocks(m) ? HIDDEN : serverReason;
    }

    /** Boshqalarning guruh/kanaldagi xabarida belgilangan so'z bormi. */
    public static boolean blocks(TLRPC.Message m) {
        if (m == null || m.out || m.peer_id instanceof TLRPC.TL_peerUser || TextUtils.isEmpty(m.message)) {
            return false;
        }
        ArrayList<String> list = words();
        if (list.isEmpty()) {
            return false;
        }
        String text = m.message.toLowerCase(Locale.ROOT);
        for (String w : list) {
            if (text.contains(w)) {
                return true;
            }
        }
        return false;
    }
}
