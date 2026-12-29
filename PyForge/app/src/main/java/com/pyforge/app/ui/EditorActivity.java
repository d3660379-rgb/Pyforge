package com.pyforge.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.pyforge.app.App;
import com.pyforge.app.R;
import com.pyforge.app.runtime.Projects;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/** Code editor with a tab per open file. Changes are saved when leaving a file. */
public final class EditorActivity extends BaseActivity {
    static final String EXTRA_PATH = "path";
    private static final String[][] SYMBOLS = {{"Tab", "    "}, {"()", "()"}, {"[]", "[]"}, {"{}", "{}"},
            {"\"\"", "\"\""}, {"''", "''"}, {":", ":"}, {"=", "="}, {"#", "#"}, {"_", "_"}, {".", "."}};
    /** Open tabs survive leaving the screen for as long as the app lives. */
    private static final ArrayList<String> OPEN = new ArrayList<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private EditText code;
    private TabLayout tabs;
    private String current;
    private boolean dirty, loading;
    private final Runnable highlight = () -> SyntaxHighlighter.apply(this, code.getText());

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_editor);
        Ui.applyInsets(findViewById(R.id.root));
        code = findViewById(R.id.code);
        tabs = findViewById(R.id.tabs);
        code.setHorizontallyScrolling(true);
        code.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (!loading) dirty = true;
                handler.removeCallbacks(highlight);
                handler.postDelayed(highlight, 300);
            }
        });
        LinearLayout bar = findViewById(R.id.symbols);
        for (String[] symbol : SYMBOLS) {
            MaterialButton key = (MaterialButton) getLayoutInflater().inflate(R.layout.item_chip, bar, false);
            key.setText(symbol[0]);
            key.setOnClickListener(v -> {
                Ui.haptic(v);
                insert(symbol[1]);
            });
            bar.addView(key);
        }
        findViewById(R.id.save).setOnClickListener(v -> {
            Ui.haptic(v);
            if (save()) Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.run).setOnClickListener(v -> {
            Ui.haptic(v);
            if (!save() || current == null) return;
            String id = App.get(this).processes().run(new File(current)).id;
            startActivity(new Intent(this, LogActivity.class).putExtra(LogActivity.EXTRA_ID, id));
        });
        findViewById(R.id.close).setOnClickListener(v -> closeTab());

        String path = getIntent().getStringExtra(EXTRA_PATH);
        OPEN.removeIf(p -> !new File(p).isFile());
        if (path != null && !OPEN.contains(path)) OPEN.add(path);
        for (String p : OPEN) tabs.addTab(tabs.newTab().setText(new File(p).getName()).setTag(p), false);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { load((String) tab.getTag()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { save(); }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
        String last = state == null ? null : state.getString("current");
        int index = Math.max(0, OPEN.indexOf(last != null && OPEN.contains(last) ? last : path));
        TabLayout.Tab tab = tabs.getTabAt(index);
        if (tab != null) tab.select();
        else finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("current", current);
    }

    private void insert(String text) {
        int start = Math.max(0, code.getSelectionStart());
        int end = Math.max(0, code.getSelectionEnd());
        code.getText().replace(Math.min(start, end), Math.max(start, end), text);
        // Put the cursor between a pair of brackets or quotes.
        boolean pair = text.equals("()") || text.equals("[]") || text.equals("{}")
                || text.equals("\"\"") || text.equals("''");
        if (pair) code.setSelection(Math.min(start, end) + 1);
    }

    private void load(String path) {
        loading = true;
        try {
            code.setText(Projects.read(new File(path)));
            code.setEnabled(true);
            current = path;
        } catch (IOException e) {
            current = null;
            code.setText("");
            code.setEnabled(false);
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
        loading = false;
        dirty = false;
    }

    private boolean save() {
        if (current == null || !dirty) return current != null;
        try {
            Projects.write(new File(current), code.getText().toString().getBytes(StandardCharsets.UTF_8));
            dirty = false;
            return true;
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private void closeTab() {
        int position = tabs.getSelectedTabPosition();
        if (position < 0 || !save() && current != null) return;
        OPEN.remove(current);
        current = null;
        tabs.removeTabAt(position);
        if (tabs.getTabCount() == 0) finish();
    }

    @Override
    protected void onPause() {
        save();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
