package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.ActionBar.ThemeColors;

import static org.telegram.messenger.LocaleController.getString;

/** FastGram: pastki bo'limlar o'rniga chapdan ochiladigan menyu (≡). */
public class FastGramSideMenu extends FrameLayout {

    private final BaseFragment fragment;
    private final View scrim;
    private final LinearLayout panel;
    private boolean opened;

    public FastGramSideMenu(Context context, BaseFragment fragment) {
        super(context);
        this.fragment = fragment;
        setVisibility(GONE);

        scrim = new View(context);
        scrim.setBackgroundColor(0x80000000);
        scrim.setOnClickListener(v -> close());
        addView(scrim, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        ScrollView scroll = new ScrollView(context);
        scroll.addView(panel);
        int width = Math.min(dp(300), (int) (AndroidUtilities.displaySize.x * 0.82f));
        addView(scroll, new LayoutParams(width, LayoutParams.MATCH_PARENT, Gravity.LEFT));
    }

    private void build() {
        panel.removeAllViews();
        ((View) panel.getParent()).setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite)); // mavzu almashganda ham to'g'ri rang
        final Context context = getContext();
        final int account = UserConfig.selectedAccount;
        final TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();

        final boolean winter = Theme.getEventType() == 0;
        LinearLayout header = new LinearLayout(context) {
            // qish mavsumida profil qismida qor yog'adi
            private final org.telegram.ui.Components.SnowflakesEffect snow = winter ? new org.telegram.ui.Components.SnowflakesEffect(0) : null;

            {
                if (snow != null) {
                    snow.setForcedColor(Color.WHITE);
                    setWillNotDraw(false);
                }
            }

            @Override
            protected void dispatchDraw(android.graphics.Canvas canvas) {
                super.dispatchDraw(canvas);
                if (snow != null && opened && org.telegram.messenger.LiteMode.isEnabled(org.telegram.messenger.LiteMode.FLAG_PARTICLES)) {
                    snow.onDraw(this, canvas);
                    invalidate();
                }
            }
        };
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), AndroidUtilities.statusBarHeight + dp(20), dp(20), dp(16));
        header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, FastGramThemes.currentHeaderColors()));
        header.setOnClickListener(v -> open(this::openProfile));

        BackupImageView avatar = new BackupImageView(context);
        avatar.setRoundRadius(dp(32));
        AvatarDrawable avatarDrawable = new AvatarDrawable(user);
        avatar.setForUserOrChat(user, avatarDrawable);
        header.addView(avatar, LayoutHelper.createLinear(64, 64));

        TextView name = new TextView(context);
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        name.setTypeface(AndroidUtilities.bold());
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setText(user != null ? UserObject.getUserName(user) : "FastGram");
        header.addView(name, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 14, 0, 0));

        TextView phone = new TextView(context);
        phone.setTextColor(0xCCFFFFFF);
        phone.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        phone.setSingleLine(true);
        String sub = "";
        if (user != null) {
            sub = !TextUtils.isEmpty(user.phone) ? org.telegram.PhoneFormat.PhoneFormat.getInstance().format("+" + user.phone) : "";
            if (!TextUtils.isEmpty(UserObject.getPublicUsername(user))) {
                sub = sub + (sub.isEmpty() ? "" : "  •  ") + "@" + UserObject.getPublicUsername(user);
            }
        }
        phone.setText(sub);
        header.addView(phone, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        panel.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        addNotice();

        TextCell ghost = new TextCell(context, 23, false, true, null);
        ghost.setTextAndCheckAndIcon("Ghost rejimi", org.telegram.messenger.FastGramGhost.isEnabled(), R.drawable.ghost, false);
        ghost.setBackground(Theme.getSelectorDrawable(false));
        panel.addView(ghost, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50));
        // ghost yoqilganda ostida qaysi bo'limlar yashirilishini tanlash
        final LinearLayout ghostParts = new LinearLayout(context);
        ghostParts.setOrientation(LinearLayout.VERTICAL);
        addGhostPart(ghostParts, "O'qilganini yashirish", org.telegram.messenger.FastGramGhost.READ);
        addGhostPart(ghostParts, "\u00ABYozmoqda\u00BB yashirish", org.telegram.messenger.FastGramGhost.TYPING);
        addGhostPart(ghostParts, "Onlaynni yashirish", org.telegram.messenger.FastGramGhost.ONLINE);
        addGhostPart(ghostParts, "Story ko'rishni yashirish", org.telegram.messenger.FastGramGhost.STORIES);
        ghostParts.setVisibility(org.telegram.messenger.FastGramGhost.isEnabled() ? VISIBLE : GONE);
        panel.addView(ghostParts, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        ghost.setOnClickListener(v -> {
            final boolean on = !org.telegram.messenger.FastGramGhost.isEnabled();
            org.telegram.messenger.FastGramGhost.setEnabled(on);
            ghost.setChecked(on);
            ghostParts.setVisibility(on ? VISIBLE : GONE);
        });

        TextCell night = new TextCell(context, 23, false, true, null);
        night.setTextAndCheckAndIcon("Tungi rejim", Theme.getActiveTheme().isDark(), R.drawable.msg_theme, false);
        night.setBackground(Theme.getSelectorDrawable(false));
        night.setOnClickListener(v -> toggleNight(night));
        panel.addView(night, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50));
        addItem("Ilova temalari", R.drawable.msg_colors, () -> FastGramThemes.showPicker(fragment.getParentActivity(), panel, null));
        addDivider();

        addItem(getString(R.string.MyProfile), R.drawable.msg_openprofile, this::openProfile);
        if (org.telegram.messenger.MessagesController.getInstance(account).newsFeedAllowed()) {
            addItem(getString(R.string.NewsTitle), R.drawable.msg_channel, () -> fragment.presentFragment(new NewsActivity()));
        }
        final boolean isBot = user != null && user.bot; // bot akkauntida Telegram bu bo'limlarga ruxsat bermaydi
        if (!isBot) {
            addItem(getString(R.string.NewGroup), R.drawable.msg_groups, () -> fragment.presentFragment(new GroupCreateActivity(new Bundle())));
            addItem(getString(R.string.Contacts), R.drawable.msg_contacts, () -> fragment.presentFragment(new ContactsActivity(null)));
            addItem(getString(R.string.Calls), R.drawable.msg_calls, () -> fragment.presentFragment(new CallLogActivity()));
            addItem(getString(R.string.SavedMessages), R.drawable.msg_saved, () -> {
                Bundle args = new Bundle();
                args.putLong("user_id", UserConfig.getInstance(account).getClientUserId());
                fragment.presentFragment(new ChatActivity(args));
            });
            addItem(getString(R.string.ArchivedChats), R.drawable.msg_archive, () -> {
                Bundle args = new Bundle();
                args.putInt("folderId", 1);
                fragment.presentFragment(new DialogsActivity(args));
            });
            addItem("Chatlarni saralash", R.drawable.msg_folders, () -> FastGramFolders.autoSort(fragment));
        }
        addItem("Xatcho'plar", R.drawable.msg_fave, this::showBookmarks);
        addItem("Kalit so'z filtri", R.drawable.msg_block, this::editKeywords);
        addItem("Yashirin chatlar", R.drawable.msg_archive_hide, () -> {
            if (ChatLock.deviceSecured()) {
                ChatLock.authenticate(this::showHidden, () -> {});
            } else {
                // ekran qulfi yo'q: chat yashirinligicha qolib ketmasin, ro'yxat ogohlantirish bilan ochiladi
                android.widget.Toast.makeText(getContext(), "Telefonda ekran qulfi yo'q — yashirin chatlar himoyasiz", android.widget.Toast.LENGTH_LONG).show();
                showHidden();
            }
        });
        addDivider();

        addItem("Mavzu va fon", R.drawable.msg_palette, () -> fragment.presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
        addItem(getString(R.string.Settings), R.drawable.msg_settings, () -> fragment.presentFragment(new SettingsActivity()));
        addItem(getString(R.string.InviteFriends), R.drawable.msg_share, () -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, org.telegram.messenger.ContactsController.getInstance(account).getInviteText(1));
            fragment.getParentActivity().startActivity(Intent.createChooser(intent, getString(R.string.InviteFriends)));
        });

        LinearLayout links = new LinearLayout(context);
        links.setOrientation(LinearLayout.HORIZONTAL);
        links.setPadding(dp(16), dp(14), dp(16), 0);
        final String channel = FastGramUpdater.channel();
        if (!TextUtils.isEmpty(channel)) {
            links.addView(linkChip("✈️  Kanalimiz", "https://t.me/" + channel), LayoutHelper.createLinear(0, 40, 1f, 0, 0, 8, 0));
        }
        links.addView(linkChip("🌐  fastgram.uz", "https://fastgram.uz"), LayoutHelper.createLinear(0, 40, 1f));
        panel.addView(links, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView version = new TextView(context);
        version.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        version.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        String vn = "";
        try {
            vn = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Exception ignore) {
        }
        final boolean play = org.telegram.messenger.ApplicationLoader.isPlayBuild();
        version.setText("FastGram " + vn + (play ? "" : "  ·  🔄 Yangilanishni tekshirish"));
        version.setGravity(Gravity.CENTER);
        version.setPadding(dp(24), dp(10), dp(24), dp(10));
        if (!play) {
            version.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 2));
            version.setOnClickListener(v -> FastGramUpdater.check(fragment.getParentActivity(), true));
        }
        panel.addView(version, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        // tizim tugmalari (Home/Orqaga) tagida qolmasin
        panel.addView(new View(context), new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, AndroidUtilities.navigationBarHeight + dp(10)));
    }

    /** Admin paneldan berilgan e'lon: bosilsa havola ochiladi. */
    private void addNotice() {
        final String[] notice = FastGramUpdater.notice(true); // menyuda ✕ yo'q, chatlar tepasida yopilgan bo'lsa ham shu yerda turadi
        if (notice == null) {
            return;
        }
        final int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
        FrameLayout card = new FrameLayout(getContext());
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Theme.multAlpha(accent, 0.10f));
        bg.setStroke(dp(1), Theme.multAlpha(accent, 0.25f));
        card.setBackground(bg);
        TextView text = new TextView(getContext());
        text.setText("\uD83D\uDCE3  " + notice[0]);
        text.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        text.setLineSpacing(dp(2), 1f);
        text.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.addView(text, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        if (!TextUtils.isEmpty(notice[1])) {
            card.setOnClickListener(v -> open(() -> org.telegram.messenger.browser.Browser.openUrl(fragment.getParentActivity(), notice[1])));
        }
        panel.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 12, 12, 4));
    }

    private TextView linkChip(String text, String url) {
        TextView chip = new TextView(getContext());
        chip.setText(text);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        chip.setTypeface(AndroidUtilities.bold());
        final int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
        chip.setTextColor(accent);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(Theme.multAlpha(accent, 0.12f));
        chip.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Theme.multAlpha(accent, 0.25f)), bg, null));
        chip.setOnClickListener(v -> open(() -> org.telegram.messenger.browser.Browser.openUrl(fragment.getParentActivity(), url)));
        return chip;
    }

    private void addGhostPart(LinearLayout parent, String text, String part) {
        TextCell cell = new TextCell(getContext(), 71, false, true, null);
        cell.setTextAndCheck(text, org.telegram.messenger.FastGramGhost.isPartSelected(part), false);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setOnClickListener(v -> {
            final boolean selected = !org.telegram.messenger.FastGramGhost.isPartSelected(part);
            org.telegram.messenger.FastGramGhost.setPartSelected(part, selected);
            cell.setChecked(selected);
        });
        parent.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44));
    }

    private void addDivider() {
        View divider = new View(getContext());
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
        panel.addView(divider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0, 6, 0, 6));
    }

    /** Kunduzgi va tungi mavzu almashadi (Chat sozlamalaridagi tugma bilan bir xil yo'l). */
    private void toggleNight(View from) {
        android.content.SharedPreferences prefs = getContext().getSharedPreferences("themeconfig", Context.MODE_PRIVATE);
        String day = prefs.getString("lastDayTheme", "Blue");
        if (Theme.getTheme(day) == null || Theme.getTheme(day).isDark()) day = "Blue";
        String night = prefs.getString("lastDarkTheme", "Dark Blue");
        if (Theme.getTheme(night) == null || !Theme.getTheme(night).isDark()) night = "Dark Blue";
        final boolean toDark = !Theme.getActiveTheme().isDark();
        final Theme.ThemeInfo info = Theme.getTheme(toDark ? night : day);
        final int[] pos = new int[2];
        from.getLocationInWindow(pos);
        pos[0] += dp(40);
        pos[1] += from.getHeight() / 2;
        // qo'lda tanlangan rejim tizimning avtomatik tungi rejimi tomonidan qaytarib yuborilmasin
        if (Theme.selectedAutoNightType != Theme.AUTO_NIGHT_TYPE_NONE) {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.saveAutoNightThemeConfig();
        }
        // menyu darhol yopiladi: mavzu almashish surati unsiz olinadi, keyingi ochilishda yangi ranglar bilan quriladi
        opened = false;
        animate().cancel();
        getChildAt(1).animate().cancel();
        scrim.animate().cancel();
        setVisibility(GONE);
        panel.removeAllViews();
        org.telegram.messenger.NotificationCenter.getGlobalInstance().postNotificationName(org.telegram.messenger.NotificationCenter.needSetDayNightTheme, info, false, pos, -1, toDark, null);
    }

    private void openProfile() {
        Bundle args = new Bundle();
        args.putLong("user_id", UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId());
        args.putBoolean("my_profile", true);
        fragment.presentFragment(new ProfileActivity(args));
    }

    private void showBookmarks() {
        final int account = UserConfig.selectedAccount;
        final org.json.JSONArray list = org.telegram.messenger.FastGramBookmarks.list(account);
        if (list.length() == 0) {
            android.widget.Toast.makeText(getContext(), "Xatcho'p yo'q. Xabarni bosib turing → «Xatcho'pga qo'shish»", android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(account);
        CharSequence[] rows = new CharSequence[list.length()];
        for (int i = 0; i < list.length(); i++) {
            org.json.JSONObject o = list.optJSONObject(i);
            long d = o.optLong("d");
            String chat;
            if (d > 0) {
                TLRPC.User u = mc.getUser(d);
                chat = u != null ? UserObject.getUserName(u) : "Chat";
            } else {
                TLRPC.Chat c = mc.getChat(-d);
                chat = c != null ? c.title : "Chat";
            }
            String t = o.optString("t");
            rows[i] = "🔖 " + chat + (t.isEmpty() ? "" : ": " + t);
        }
        new org.telegram.ui.ActionBar.AlertDialog.Builder(getContext())
                .setTitle("Xatcho'plar")
                .setItems(rows, (dlg, which) -> {
                    org.json.JSONObject o = list.optJSONObject(which);
                    long d = o.optLong("d");
                    Bundle args = new Bundle();
                    if (d > 0) {
                        args.putLong("user_id", d);
                    } else {
                        args.putLong("chat_id", -d);
                    }
                    args.putInt("message_id", o.optInt("m"));
                    fragment.presentFragment(new ChatActivity(args));
                })
                .setNegativeButton(getString(R.string.Close), null)
                .show();
    }

    private void editKeywords() {
        final Context context = getContext();
        final android.widget.EditText input = new android.widget.EditText(context);
        input.setHint("sotiladi, arzon, reklama");
        input.setText(org.telegram.messenger.FastGramKeywords.get());
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        FrameLayout box = new FrameLayout(context);
        box.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 22, 4, 22, 0));
        new org.telegram.ui.ActionBar.AlertDialog.Builder(context)
                .setTitle("Kalit so'z filtri")
                .setMessage("Guruh va kanallarda shu so'zlar bor xabarlar yashiriladi. So'zlarni vergul bilan yozing.")
                .setView(box)
                .setPositiveButton(getString(R.string.Save), (d, w) -> {
                    org.telegram.messenger.FastGramKeywords.set(input.getText().toString());
                    android.widget.Toast.makeText(context, "Saqlandi. Ochiq chatlarda qayta kirgandan keyin ishlaydi", android.widget.Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    // Yashirin chatlar ro'yxati: telefon qulfidan keyin ochiladi
    private void showHidden() {
        final int account = UserConfig.selectedAccount;
        final java.util.ArrayList<Long> ids = org.telegram.messenger.FastGramHidden.list(account);
        if (ids.isEmpty()) {
            android.widget.Toast.makeText(getContext(), "Yashirin chat yo'q. Chat ichida ⋮ → «Chatni yashirish»", android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(account);
        CharSequence[] names = new CharSequence[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            long id = ids.get(i);
            if (id > 0) {
                TLRPC.User u = mc.getUser(id);
                names[i] = u != null ? UserObject.getUserName(u) : String.valueOf(id);
            } else {
                TLRPC.Chat c = mc.getChat(-id);
                names[i] = c != null ? c.title : String.valueOf(id);
            }
        }
        new org.telegram.ui.ActionBar.AlertDialog.Builder(getContext())
                .setTitle("Yashirin chatlar")
                .setItems(names, (d, which) -> {
                    long id = ids.get(which);
                    Bundle args = new Bundle();
                    if (id > 0) {
                        args.putLong("user_id", id);
                    } else {
                        args.putLong("chat_id", -id);
                    }
                    fragment.presentFragment(new ChatActivity(args));
                })
                .setNegativeButton(getString(R.string.Close), null)
                .show();
    }

    private void addItem(String text, int icon, Runnable action) {
        TextCell cell = new TextCell(getContext());
        cell.setTextAndIcon(text, icon, false);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setOnClickListener(v -> open(action));
        panel.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50));
    }

    /** Menyuni yopib, bandni ochadi (ekran almashishi yopilish animatsiyasi bilan to'qnashmasin). */
    private void open(Runnable action) {
        close();
        AndroidUtilities.runOnUIThread(action, 180);
    }

    public boolean isOpened() {
        return opened;
    }

    public void show() {
        if (opened || fragment.getParentActivity() == null) return;
        opened = true;
        build();
        View scroll = getChildAt(1);
        setVisibility(VISIBLE);
        scroll.setTranslationX(-scroll.getLayoutParams().width);
        scrim.setAlpha(0f);
        scroll.animate().translationX(0).setDuration(260).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
        scrim.animate().alpha(1f).setDuration(220).start();
    }

    public void close() {
        if (!opened) return;
        opened = false;
        View scroll = getChildAt(1);
        scroll.animate().translationX(-scroll.getWidth()).setDuration(200).setInterpolator(CubicBezierInterpolator.EASE_OUT).start();
        scrim.animate().alpha(0f).setDuration(200).withEndAction(() -> {
            if (!opened) setVisibility(GONE);
        }).start();
    }
}
