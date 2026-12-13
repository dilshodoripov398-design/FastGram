package org.telegram.messenger;

import java.util.regex.Pattern;

/** Ilova nomini matnlarda "Telegram" o'rniga "FastGram" qiladi (server tarjimalarida ham). */
public final class Brand {
    // Telegram xizmatining o'zi haqidagi matnlar o'zgarmaydi: kirish kodi, shartlar, pullik xizmatlar
    private static final Pattern KEEP_KEY = Pattern.compile("(?i)code|sentapp|terms|privacy|policy|support|premium|stars|gift|business|faq|passport");
    // kalit noma'lum bo'lsa (release), matnning o'zidan aniqlanadi
    private static final Pattern KEEP_VALUE = Pattern.compile("(?i)\\bcode\\b|\\bkod|код|terms|privacy|policy|support|premium|stars|business|passport|maxfiylik|shartlar|услови|конфиденц");
    // ilovaning o'zidan ruxsat so'raydigan matnlar ("code" so'zi bo'lsa ham) doim almashtiriladi
    private static final Pattern APP = Pattern.compile("(?i)allow Telegram|разрешите Telegram|Telegram(?:ga)? ruxsat");
    private static final Pattern NAME = Pattern.compile("(?<![A-Za-z0-9_./@#-])(?:Telegram|Телеграмм?)(?![A-Z0-9_]|\\.[a-z]| (?:Premium|Stars|Business|FAQ|Desktop|Web|Passport|API))");

    private static final Pattern SERVERS = Pattern.compile("FastGram(?='s (?:heavily encrypted )?(?:cloud|servers))");

    public static String apply(String key, String value) {
        if (value == null || (value.indexOf("Telegram") < 0 && value.indexOf("Телеграм") < 0)) return value;
        if (!APP.matcher(value).find() && (key != null ? KEEP_KEY.matcher(key).find() : KEEP_VALUE.matcher(value).find())) return value;
        // serverlar Telegram'niki: "FastGram's ... cloud/servers" deyilmaydi
        return SERVERS.matcher(NAME.matcher(value).replaceAll("FastGram")).replaceAll("Telegram");
    }
}
