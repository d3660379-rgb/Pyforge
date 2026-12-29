package com.pyforge.app.ui;

import android.os.Handler;
import android.os.Looper;

import androidx.fragment.app.Fragment;

import com.pyforge.app.App;

/** Calls tick() while the screen is visible. */
public abstract class TickingFragment extends Fragment {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            tick();
            handler.postDelayed(this, interval());
        }
    };

    protected abstract void tick();

    protected long interval() { return 1000; }

    protected App app() { return App.get(requireContext()); }

    @Override
    public void onResume() {
        super.onResume();
        handler.post(loop);
    }

    @Override
    public void onPause() {
        handler.removeCallbacks(loop);
        super.onPause();
    }
}
