package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;
import org.telegram.ui.Components.LayoutHelper;

import java.util.HashMap;

/**
 * FastGram: ilova sozlamalari va yon menyuda tanlanadigan 5 xil tayyor dizayn temasi.
 * Har bir tema Telegram mavzusi, aksent rangi, xabar pufakchalari, chat foni va yon menyu rangini yangilaydi.
 */
public final class FastGramThemes {

    private static final String PREFS = "fastgram_theme";
    private static final String KEY_THEME_ID = "theme_id";
    private static final String PATTERN_SLUG = "fqv01SQemVIBAAAApND8LDRUhRU";

    public static final class ThemeSpec {
        public final String id;
        public final String title;
        public final String subtitle;
        public final String baseKey;
        public final int accentId;
        public final boolean dark;
        public final int accentColor;
        public final int bubbleStart;
        public final int bubbleEnd;
        public final int headerStart;
        public final int headerMid;
        public final int headerEnd;
        public final int[] bgColors;
        public final float patternIntensity;

        ThemeSpec(
                String id,
                String title,
                String subtitle,
                String baseKey,
                int accentId,
                boolean dark,
                int accentColor,
                int bubbleStart,
                int bubbleEnd,
                int headerStart,
                int headerMid,
                int headerEnd,
                int[] bgColors,
                float patternIntensity
        ) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.baseKey = baseKey;
            this.accentId = accentId;
            this.dark = dark;
            this.accentColor = accentColor;
            this.bubbleStart = bubbleStart;
            this.bubbleEnd = bubbleEnd;
            this.headerStart = headerStart;
            this.headerMid = headerMid;
            this.headerEnd = headerEnd;
            this.bgColors = bgColors;
            this.patternIntensity = patternIntensity;
        }
    }

    public static final ThemeSpec[] ALL = new ThemeSpec[] {
            new ThemeSpec(
                    "indigo",
                    "FastGram Indigo",
                    "Kunduzgi \u00b7 Standart dizayn",
                    "Blue",
                    Theme.DEFALT_THEME_ACCENT_ID,
                    false,
                    ThemeColors.FASTGRAM_COLOR,
                    0xFF4C7DFF,
                    0xFF8B5CF6,
                    0xFF2F7BFF,
                    ThemeColors.FASTGRAM_COLOR,
                    ThemeColors.FASTGRAM_COLOR_END,
                    new int[] { 0xFFC4D8FF, 0xFF8FA6F2, 0xFFCDBDF6, 0xFF9CC3F0 },
                    0.34f
            ),
            new ThemeSpec(
                    "dark_indigo",
                    "Tungi Indigo",
                    "Tungi \u00b7 Chuqur ko'k-binafsha",
                    "Dark Blue",
                    0,
                    true,
                    0xFF6168F6,
                    0xFF4A5BD6,
                    0xFF7646D9,
                    0xFF21368F,
                    0xFF4A5BD6,
                    0xFF7646D9,
                    new int[] { 0xFF10122A, 0xFF1D1C40, 0xFF121430, 0xFF1A1638 },
                    0.38f
            ),
            new ThemeSpec(
                    "emerald",
                    "Zumrad",
                    "Kunduzgi \u00b7 Sokin yashil",
                    "Blue",
                    90,
                    false,
                    0xFF0E9F6E,
                    0xFF10B981,
                    0xFF059669,
                    0xFF047857,
                    0xFF10B981,
                    0xFF0D9488,
                    new int[] { 0xFFD1FAE5, 0xFFA7F3D0, 0xFF6EE7B7, 0xFFCCFBF1 },
                    0.38f
            ),
            new ThemeSpec(
                    "sunset",
                    "Shafaq",
                    "Kunduzgi \u00b7 Issiq pushti-olov",
                    "Blue",
                    91,
                    false,
                    0xFFE11D48,
                    0xFFF43F5E,
                    0xFFF97316,
                    0xFFDB2777,
                    0xFFF43F5E,
                    0xFFF97316,
                    new int[] { 0xFFFFE4E6, 0xFFFBCFE8, 0xFFFDE68A, 0xFFFED7AA },
                    0.42f
            ),
            new ThemeSpec(
                    "black_neon",
                    "Qora Neon",
                    "Tungi \u00b7 AMOLED kiber ko'k",
                    "Night",
                    92,
                    true,
                    0xFF06B6D4,
                    0xFF0284C7,
                    0xFF2563EB,
                    0xFF0F172A,
                    0xFF0284C7,
                    0xFF06B6D4,
                    new int[] { 0xFF060913, 0xFF0B1324, 0xFF08101E, 0xFF0D1B2A },
                    -0.50f
            )
    };

    private FastGramThemes() {
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Mavjud built-in ThemeInfo'larga FastGram maxsus aksentlarini (90, 91, 92) kafolatlab qo'shadi. */
    public static void ensureBuiltInAccents(HashMap<String, Theme.ThemeInfo> themesDict) {
        if (themesDict == null) {
            return;
        }
        for (ThemeSpec spec : ALL) {
            if (spec.accentId < 90 || spec.accentId >= 99) {
                continue;
            }
            ensureBuiltInAccent(themesDict.get(spec.baseKey), spec);
        }
    }

    private static void ensureBuiltInAccent(Theme.ThemeInfo info, ThemeSpec spec) {
        if (info == null || spec.accentId < 90 || spec.accentId >= 99) {
            return;
        }
        if (info.themeAccentsMap == null || info.themeAccents == null) {
            return;
        }
        Theme.ThemeAccent accent = info.themeAccentsMap.get(spec.accentId);
        if (accent == null) {
            accent = new Theme.ThemeAccent();
            accent.id = spec.accentId;
            accent.parentTheme = info;
            info.themeAccentsMap.put(accent.id, accent);
            info.themeAccents.add(accent);
            info.defaultAccentCount++;
        }
        accent.accentColor = spec.accentColor;
        accent.myMessagesAccentColor = spec.bubbleStart;
        accent.myMessagesGradientAccentColor1 = spec.bubbleEnd;
        accent.backgroundOverrideColor = spec.bgColors[0];
        accent.backgroundGradientOverrideColor1 = spec.bgColors[1];
        accent.backgroundGradientOverrideColor2 = spec.bgColors[2];
        accent.backgroundGradientOverrideColor3 = spec.bgColors[3];
        accent.patternSlug = PATTERN_SLUG;
        accent.patternIntensity = spec.patternIntensity;
        accent.backgroundRotation = 45;
    }

    public static ThemeSpec current() {
        Theme.ThemeInfo active = Theme.getActiveTheme();
        if (active != null) {
            String key = active.getKey();
            int aid = active.currentAccentId;
            for (ThemeSpec spec : ALL) {
                if (spec.baseKey.equals(key) && spec.accentId == aid) {
                    return spec;
                }
            }
        }
        String savedId = prefs().getString(KEY_THEME_ID, null);
        if (!TextUtils.isEmpty(savedId)) {
            for (ThemeSpec spec : ALL) {
                if (spec.id.equals(savedId) && (active == null || spec.dark == active.isDark())) {
                    return spec;
                }
            }
        }
        return (active != null && active.isDark()) ? ALL[1] : ALL[0];
    }

    public static int[] currentHeaderColors() {
        ThemeSpec spec = current();
        return new int[] { spec.headerStart, spec.headerMid, spec.headerEnd };
    }

    public static void apply(ThemeSpec spec, View fromView, Runnable onApplied) {
        if (spec == null) {
            return;
        }
        Theme.ThemeInfo themeInfo = Theme.getTheme(spec.baseKey);
        if (themeInfo == null) {
            return;
        }
        ensureBuiltInAccent(themeInfo, spec);

        prefs().edit().putString(KEY_THEME_ID, spec.id).apply();

        SharedPreferences themeConfig = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        themeConfig.edit()
                .putString(spec.dark ? "lastDarkTheme" : "lastDayTheme", themeInfo.getKey())
                .commit();

        if (Theme.selectedAutoNightType != Theme.AUTO_NIGHT_TYPE_NONE) {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.saveAutoNightThemeConfig();
        }

        themeInfo.setCurrentAccentId(spec.accentId);
        Theme.saveThemeAccents(themeInfo, true, false, true, false);
        Theme.switchThemeWithReveal(themeInfo, false, spec.accentId, fromView);

        if (onApplied != null) {
            AndroidUtilities.runOnUIThread(onApplied, 120);
        }
    }

    public static void showPicker(Activity activity, View anchorView, Runnable onApplied) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final ThemeSpec active = current();

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(8), dp(16), dp(8));

        final AlertDialog[] holder = new AlertDialog[1];

        for (ThemeSpec spec : ALL) {
            boolean selected = spec.id.equals(active.id);
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setCornerRadius(dp(14));
            cardBg.setColor(selected
                    ? Theme.multAlpha(spec.accentColor, Theme.isCurrentThemeDark() ? 0.22f : 0.12f)
                    : Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.08f));
            cardBg.setStroke(dp(selected ? 2 : 1), selected
                    ? spec.accentColor
                    : Theme.multAlpha(Theme.getColor(Theme.key_divider), 0.6f));
            card.setBackground(cardBg);

            FrameLayout swatch = new FrameLayout(activity);
            GradientDrawable swatchBg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] { spec.headerStart, spec.headerMid, spec.headerEnd }
            );
            swatchBg.setCornerRadius(dp(12));
            swatch.setBackground(swatchBg);

            View bubble = new View(activity);
            GradientDrawable bubbleBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[] { spec.bubbleStart, spec.bubbleEnd }
            );
            bubbleBg.setCornerRadius(dp(5));
            bubble.setBackground(bubbleBg);
            swatch.addView(bubble, LayoutHelper.createFrame(22, 10, Gravity.CENTER));
            card.addView(swatch, LayoutHelper.createLinear(44, 44, 0, 0, 12, 0));

            LinearLayout texts = new LinearLayout(activity);
            texts.setOrientation(LinearLayout.VERTICAL);

            TextView title = new TextView(activity);
            title.setText(spec.title);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            title.setTypeface(AndroidUtilities.bold());
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            texts.addView(title);

            TextView subtitle = new TextView(activity);
            subtitle.setText(spec.subtitle);
            subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            texts.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

            card.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

            if (selected) {
                ImageView check = new ImageView(activity);
                check.setImageResource(R.drawable.ic_ab_done);
                check.setColorFilter(spec.accentColor);
                card.addView(check, LayoutHelper.createLinear(22, 22, 8, 0, 2, 0));
            }

            card.setOnClickListener(v -> {
                if (holder[0] != null) {
                    holder[0].dismiss();
                }
                apply(spec, anchorView != null ? anchorView : v, onApplied);
            });

            container.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(container);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Ilova temalari")
                .setView(scroll)
                .setNegativeButton("Yopish", null)
                .create();
        holder[0] = dialog;
        dialog.show();
    }
}
