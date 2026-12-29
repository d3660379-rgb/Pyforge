package com.pyforge.app.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import com.pyforge.app.App;
import com.pyforge.app.R;
import com.pyforge.app.runtime.ScriptInstance;

/** Full log of one process with stdin for input(). */
public final class LogActivity extends BaseActivity {
    static final String EXTRA_ID = "id";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ui.LogBinder binder;
    private ScriptInstance instance;
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            binder.bind(instance.log);
            handler.postDelayed(this, 300);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        instance = App.get(this).processes().find(getIntent().getStringExtra(EXTRA_ID));
        if (instance == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_log);
        Ui.applyInsets(findViewById(R.id.root));
        ((TextView) findViewById(R.id.title)).setText(instance.name());
        binder = new Ui.LogBinder(findViewById(R.id.output), (ScrollView) findViewById(R.id.scroll));
        EditText input = findViewById(R.id.input);
        findViewById(R.id.send).setOnClickListener(v -> {
            instance.write(input.getText().toString());
            input.setText("");
        });
        findViewById(R.id.clear).setOnClickListener(v -> instance.log.clear());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (instance != null) handler.post(loop);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(loop);
        super.onPause();
    }
}
