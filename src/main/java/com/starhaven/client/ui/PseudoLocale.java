package com.starhaven.client.ui;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/**
 * The long pseudo-locale of the Stage 7 text check: every translated string about 40 % longer (letters doubled evenly
 * through each word, so words get longer and wrap like German or Finnish would), format arguments and colour codes
 * left intact. Only the client test harness switches it on.
 */
public final class PseudoLocale extends Language {

    private final Language base;

    private PseudoLocale(Language base) {
        this.base = base;
    }

    public static boolean active() {
        return Language.getInstance() instanceof PseudoLocale;
    }

    public static void enable(boolean on) {
        Language now = Language.getInstance();
        if (on && !(now instanceof PseudoLocale)) Language.inject(new PseudoLocale(now));
        if (!on && now instanceof PseudoLocale p) Language.inject(p.base);
    }

    @Override
    public String getOrDefault(String key, String fallback) {
        String s = base.getOrDefault(key, fallback);
        return base.has(key) ? pad(s) : s;
    }

    @Override
    public boolean has(String key) {
        return base.has(key);
    }

    @Override
    public boolean isDefaultRightToLeft() {
        return base.isDefaultRightToLeft();
    }

    @Override
    public FormattedCharSequence getVisualOrder(FormattedText text) {
        return base.getVisualOrder(text);
    }

    /** About +40 % visible length: every n-th letter doubled; %s / %1$s / %% and § codes untouched. */
    static String pad(String s) {
        int letters = 0;
        for (int i = 0; i < s.length(); i++) if (Character.isLetter(s.charAt(i))) letters++;
        if (letters == 0) return s;
        int extra = Math.max(1, (int) Math.ceil(s.length() * 0.4));
        double every = Math.max(1.0, letters / (double) extra);
        StringBuilder out = new StringBuilder(s.length() + extra + 4);
        double next = 0;
        int seen = 0, added = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '%' && i + 1 < s.length()) {   // a format argument: copy it whole
                int j = i + 1;
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '$')) j++;
                if (j < s.length()) j++;
                out.append(s, i, j);
                i = j - 1;
                continue;
            }
            if (c == '§' && i + 1 < s.length()) {
                out.append(c).append(s.charAt(i + 1));
                i++;
                continue;
            }
            out.append(c);
            if (Character.isLetter(c)) {
                if (seen >= next && added < extra) {
                    out.append(c);
                    added++;
                    next += every;
                }
                seen++;
            }
        }
        // short strings with few letters: make up the rest at the end of the last word
        while (added < extra) {
            out.append('~');
            added++;
        }
        return out.toString();
    }
}
