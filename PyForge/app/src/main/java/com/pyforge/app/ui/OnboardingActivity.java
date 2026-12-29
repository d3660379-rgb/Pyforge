package com.pyforge.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.pyforge.app.Prefs;
import com.pyforge.app.R;

/** Three questions and a welcome card, shown once. */
public final class OnboardingActivity extends BaseActivity {
    private static final int[] TITLES = {R.string.q_experience, R.string.q_goal, R.string.q_guard};
    private static final int[] OPTIONS = {R.array.experience, R.array.goals, R.array.guard_options};
    private final int[] answers = {-1, -1, -1};
    private int step;
    private TextView progress, title;
    private RadioGroup group;
    private View card;
    private MaterialButton next;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_onboarding);
        Ui.applyInsets(findViewById(R.id.root));
        progress = findViewById(R.id.progress);
        title = findViewById(R.id.title);
        group = findViewById(R.id.options);
        card = findViewById(R.id.welcome_card);
        next = findViewById(R.id.next);
        if (state != null) {
            step = state.getInt("step");
            int[] saved = state.getIntArray("answers");
            if (saved != null) System.arraycopy(saved, 0, answers, 0, 3);
        }
        group.setOnCheckedChangeListener((g, id) -> {
            View checked = g.findViewById(id);
            // clearCheck() also reports the button being unchecked: ignore that call.
            if (!(checked instanceof RadioButton) || !((RadioButton) checked).isChecked() || step > 2) return;
            answers[step] = (int) checked.getTag();
            next.setEnabled(true);
        });
        next.setOnClickListener(v -> {
            Ui.haptic(v);
            if (step < 3) {
                step++;
                show();
            } else {
                finishOnboarding();
            }
        });
        show();
    }

    private void show() {
        boolean done = step > 2;
        card.setVisibility(done ? View.VISIBLE : View.GONE);
        group.setVisibility(done ? View.GONE : View.VISIBLE);
        title.setVisibility(done ? View.GONE : View.VISIBLE);
        next.setText(done ? R.string.start_forging : R.string.next);
        progress.setText(done ? "■ ■ ■" : getString(R.string.step, step + 1));
        if (done) {
            next.setEnabled(true);
            return;
        }
        title.setText(TITLES[step]);
        group.clearCheck();
        group.removeAllViews();
        String[] items = getResources().getStringArray(OPTIONS[step]);
        int selected = answers[step];
        for (int i = 0; i < items.length; i++) {
            RadioButton button = (RadioButton) getLayoutInflater().inflate(R.layout.item_option, group, false);
            button.setId(View.generateViewId());
            button.setTag(i);
            button.setText(items[i]);
            group.addView(button);
            if (i == selected) group.check(button.getId());
        }
        next.setEnabled(selected >= 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("step", step);
        out.putIntArray("answers", answers);
    }

    private void finishOnboarding() {
        boolean maximum = answers[2] == 0;
        new Prefs(this).finishOnboarding(answers[0], answers[1], maximum);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
