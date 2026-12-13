package org.telegram.ui;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/** Chatlarni avto-saralash: bir bosishda Shaxsiy / Guruhlar / Kanallar / Botlar papkalari (oddiy Telegram papkalari — barcha qurilmalarda ko'rinadi). */
public class FastGramFolders {

    static final String[] NAMES = {"Shaxsiy", "Guruhlar", "Kanallar", "Botlar"};
    static final int[] FLAGS = {
            MessagesController.DIALOG_FILTER_FLAG_CONTACTS | MessagesController.DIALOG_FILTER_FLAG_NON_CONTACTS,
            MessagesController.DIALOG_FILTER_FLAG_GROUPS,
            MessagesController.DIALOG_FILTER_FLAG_CHANNELS,
            MessagesController.DIALOG_FILTER_FLAG_BOTS,
    };

    public static void autoSort(BaseFragment fragment) {
        create(fragment, 0, 0);
    }

    // Papkalar ketma-ket yaratiladi: keyingisining id'si oldingisi qo'shilgandan keyin tanlanadi.
    private static void create(BaseFragment fragment, int index, int added) {
        MessagesController mc = fragment.getMessagesController();
        while (index < NAMES.length && exists(mc, FLAGS[index])) {
            index++;
        }
        if (index >= NAMES.length) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.done, added > 0 ? "📂 Papkalar tayyor: " + added + " ta" : "📂 Papkalar allaqachon bor").show();
            return;
        }
        if (!fragment.getUserConfig().isPremium() && mc.getDialogFilters().size() - 1 >= mc.config.dialogFiltersLimitDefault.get()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, "Papkalar soni chegarasiga yetdi. Keraksiz papkani o'chiring").show();
            return;
        }
        MessagesController.DialogFilter filter = new MessagesController.DialogFilter();
        filter.name = NAMES[index];
        filter.id = 2;
        while (mc.dialogFiltersById.get(filter.id) != null) {
            filter.id++;
        }
        filter.order = mc.getDialogFilters().size();
        filter.pendingUnreadCount = filter.unreadCount = -1;
        filter.flags = FLAGS[index] | MessagesController.DIALOG_FILTER_FLAG_EXCLUDE_ARCHIVED;
        filter.color = -1;
        final int next = index + 1;
        FilterCreateActivity.saveFilterToServer(filter, filter.flags, filter.name, filter.entities, false, filter.color, filter.alwaysShow, filter.neverShow, filter.pinnedDialogs, true, false, true, true, true, fragment, () -> {
            fragment.getNotificationCenter().postNotificationName(NotificationCenter.dialogFiltersUpdated);
            create(fragment, next, added + 1);
        });
    }

    /** Shu turdagi chatlarni ko'rsatadigan papka bormi (qo'lda tanlangan chatlarsiz). */
    static boolean exists(MessagesController mc, int flags) {
        for (MessagesController.DialogFilter f : mc.getDialogFilters()) {
            if (!f.isDefault() && (f.flags & MessagesController.DIALOG_FILTER_FLAG_ALL_CHATS) == flags && f.alwaysShow.isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
