package com.pyforge.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.pyforge.app.App;
import com.pyforge.app.Prefs;
import com.pyforge.app.R;
import com.pyforge.app.service.ServerService;

public final class MainActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!new Prefs(this).onboarded()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        Ui.applyInsets(findViewById(R.id.root));
        BottomNavigationView navigation = findViewById(R.id.navigation);
        navigation.setOnItemSelectedListener(item -> {
            Ui.haptic(navigation);
            show(item.getItemId());
            return true;
        });
        if (state == null) show(R.id.nav_dashboard);
    }

    private void show(int id) {
        Fragment fragment = id == R.id.nav_server ? new ServerFragment()
                : id == R.id.nav_web ? new WebFragment()
                : id == R.id.nav_workspace ? new WorkspaceFragment()
                : new DashboardFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.content, fragment).commit();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Covers the first launch with "maximum protection" and a restart after the app was killed.
        if (new Prefs(this).onboarded() && new Prefs(this).serverMode() && !ServerService.isRunning()
                && !App.get(this).guard().isCritical()) {
            ServerMode.set(this, true);
            App.get(this).processes().restore();
        }
    }
}
