package com.pyforge.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context context) { sp = context.getSharedPreferences("pyforge", Context.MODE_PRIVATE); }

    public boolean onboarded() { return sp.getBoolean("onboarded", false); }

    /** 0 expert, 1 pro, 2 experienced, 3 beginner, 4 newbie. */
    public int experience() { return sp.getInt("experience", 2); }

    /** 0 bots, 1 web, 2 scripts, 3 learning. */
    public int goal() { return sp.getInt("goal", 2); }

    public boolean serverMode() { return sp.getBoolean("server_mode", false); }

    public void setServerMode(boolean on) { sp.edit().putBoolean("server_mode", on).apply(); }

    public void finishOnboarding(int experience, int goal, boolean serverMode) {
        sp.edit().putInt("experience", experience).putInt("goal", goal)
                .putBoolean("server_mode", serverMode).putBoolean("onboarded", true).apply();
    }

    public boolean isNovice() { return experience() >= 3; }

    public boolean isPro() { return experience() <= 1; }

    public String instances() { return sp.getString("instances", "[]"); }

    public void setInstances(String json) { sp.edit().putString("instances", json).apply(); }
}
