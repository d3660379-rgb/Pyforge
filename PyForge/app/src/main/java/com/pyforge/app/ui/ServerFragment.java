package com.pyforge.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.pyforge.app.Prefs;
import com.pyforge.app.R;
import com.pyforge.app.service.ServerService;
import com.pyforge.app.widget.PulseDotView;

public final class ServerFragment extends TickingFragment {
    private MaterialSwitch server;
    private TextView status, battery;
    private PulseDotView dot;
    private MaterialButton exempt;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        View v = inflater.inflate(R.layout.fragment_server, parent, false);
        server = v.findViewById(R.id.server_switch);
        status = v.findViewById(R.id.status);
        battery = v.findViewById(R.id.battery);
        dot = v.findViewById(R.id.dot);
        exempt = v.findViewById(R.id.exempt);
        server.setOnClickListener(s -> {
            Ui.haptic(s);
            ServerMode.set(requireActivity(), server.isChecked());
        });
        exempt.setOnClickListener(b -> {
            Ui.haptic(b);
            ServerMode.requestIgnoreBatteryOptimizations(requireActivity());
        });
        v.findViewById(R.id.stop_all).setOnClickListener(b -> {
            Ui.haptic(b);
            app().processes().stopAll();
        });
        return v;
    }

    @Override
    protected void tick() {
        boolean on = new Prefs(requireContext()).serverMode();
        boolean running = on && ServerService.isRunning();
        server.setChecked(on);
        dot.setState(requireContext().getColor(running ? R.color.forge_cyan : R.color.forge_stroke), running);
        status.setText(getString(running ? R.string.server_on : R.string.server_off,
                app().processes().activeCount()));
        battery.setText(getString(R.string.battery_level, app().guard().percent()));
        boolean ignored = ServerMode.ignoresBatteryOptimizations(requireActivity());
        exempt.setEnabled(!ignored);
        exempt.setText(ignored ? R.string.exempt_done : R.string.exempt_request);
    }
}
