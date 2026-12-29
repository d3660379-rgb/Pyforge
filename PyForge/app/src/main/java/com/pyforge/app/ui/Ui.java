package com.pyforge.app.ui;

import android.content.Context;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.pyforge.app.core.RingLog;

final class Ui {
    private Ui() { }

    static void haptic(View view) {
        view.performHapticFeedback(Build.VERSION.SDK_INT >= 30
                ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
    }

    /** Edge-to-edge: pad the root by system bars and the keyboard. */
    static void applyInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Redraws a log only when it changed and keeps the scroll pinned to the bottom. */
    static final class LogBinder {
        private final TextView view;
        private final ScrollView scroll;
        private long version = -1;
        private RingLog bound;

        LogBinder(TextView view, ScrollView scroll) {
            this.view = view;
            this.scroll = scroll;
        }

        void bind(RingLog log) {
            long now = log.version();
            if (log == bound && now == version) return;
            boolean atBottom = bound != log || !scroll.canScrollVertically(1);
            bound = log;
            version = now;
            view.setText(log.text());
            if (atBottom) scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
