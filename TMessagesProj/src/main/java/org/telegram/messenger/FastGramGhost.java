package org.telegram.messenger;

/**
 * FastGram ghost rejimi: tanlangan narsalar serverga yuborilmaydi (o'qilganlik, "yozmoqda...", onlayn holat, story ko'rish).
 * Mahalliy holat (o'qilgan, tinglangan) odatdagidek yangilanadi, faqat boshqalarga bildirilmaydi.
 */
public final class FastGramGhost {

    public static final String READ = "fg_ghost_read";
    public static final String TYPING = "fg_ghost_typing";
    public static final String ONLINE = "fg_ghost_online";
    public static final String STORIES = "fg_ghost_stories";

    private FastGramGhost() {
    }

    public static boolean isEnabled() {
        return MessagesController.getGlobalMainSettings().getBoolean("fg_ghost", false);
    }

    public static void setEnabled(boolean enabled) {
        MessagesController.getGlobalMainSettings().edit().putBoolean("fg_ghost", enabled).apply();
    }

    /** Bo'lim tanlanganmi (ghost o'chiq bo'lsa ham saqlanadi; yangi foydalanuvchida hammasi yoqiq). */
    public static boolean isPartSelected(String part) {
        return MessagesController.getGlobalMainSettings().getBoolean(part, true);
    }

    public static void setPartSelected(String part, boolean selected) {
        MessagesController.getGlobalMainSettings().edit().putBoolean(part, selected).apply();
    }

    private static boolean active(String part) {
        return isEnabled() && isPartSelected(part);
    }

    public static boolean hideRead() {
        return active(READ);
    }

    public static boolean hideTyping() {
        return active(TYPING);
    }

    public static boolean hideOnline() {
        return active(ONLINE);
    }

    public static boolean hideStories() {
        return active(STORIES);
    }
}
