package com.pyforge.app.ui;

import android.content.Context;
import android.text.Editable;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import com.pyforge.app.R;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class SyntaxHighlighter {
    private static final int LIMIT = 40_000;
    private static final Pattern TOKENS = Pattern.compile(
            "(#[^\\n]*)"
            + "|(\"\"\"[\\s\\S]*?\"\"\"|'''[\\s\\S]*?'''|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*')"
            + "|\\b(False|None|True|and|as|assert|async|await|break|class|continue|def|del|elif|else|except"
            + "|finally|for|from|global|if|import|in|is|lambda|nonlocal|not|or|pass|raise|return|try|while"
            + "|with|yield)\\b"
            + "|\\b(\\d+(?:\\.\\d+)?)\\b");

    private SyntaxHighlighter() { }

    static void apply(Context context, Editable text) {
        for (ForegroundColorSpan span : text.getSpans(0, text.length(), ForegroundColorSpan.class)) {
            text.removeSpan(span);
        }
        if (text.length() > LIMIT) return;
        int[] colors = {R.color.forge_muted, R.color.code_string, R.color.forge_orange, R.color.forge_cyan};
        Matcher m = TOKENS.matcher(text);
        while (m.find()) {
            for (int g = 1; g <= 4; g++) {
                if (m.group(g) != null) {
                    text.setSpan(new ForegroundColorSpan(context.getColor(colors[g - 1])),
                            m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    break;
                }
            }
        }
    }
}
