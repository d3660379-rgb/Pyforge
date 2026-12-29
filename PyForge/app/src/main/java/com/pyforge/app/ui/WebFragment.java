package com.pyforge.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.pyforge.app.R;
import com.pyforge.app.runtime.ScriptInstance;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;

public final class WebFragment extends TickingFragment {
    private LinearLayout servers;
    private TextView empty, lan;
    private String shown = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        View v = inflater.inflate(R.layout.fragment_web, parent, false);
        servers = v.findViewById(R.id.servers);
        empty = v.findViewById(R.id.empty);
        lan = v.findViewById(R.id.lan);
        shown = "";
        EditText port = v.findViewById(R.id.port);
        v.findViewById(R.id.open).setOnClickListener(b -> {
            Ui.haptic(b);
            try {
                int number = Integer.parseInt(port.getText().toString().trim());
                if (number < 1 || number > 65535) throw new NumberFormatException();
                PreviewSheet.show(this, "http://localhost:" + number + "/");
            } catch (NumberFormatException e) {
                port.setError(getString(R.string.bad_port));
            }
        });
        return v;
    }

    @Override
    protected void tick() {
        StringBuilder key = new StringBuilder();
        for (ScriptInstance s : app().processes().instances()) {
            if (s.port() > 0) key.append(s.id).append(':').append(s.port()).append(';');
        }
        empty.setVisibility(key.length() == 0 ? View.VISIBLE : View.GONE);
        lan.setText(getString(R.string.lan_hint, lanAddress()));
        if (key.toString().equals(shown)) return;
        shown = key.toString();
        servers.removeAllViews();
        for (ScriptInstance s : app().processes().instances()) {
            if (s.port() <= 0) continue;
            View row = getLayoutInflater().inflate(R.layout.item_server, servers, false);
            ((TextView) row.findViewById(R.id.name)).setText(s.name());
            MaterialButton open = row.findViewById(R.id.open);
            String url = "http://localhost:" + s.port() + "/";
            open.setText(getString(R.string.open_port, s.port()));
            open.setOnClickListener(b -> PreviewSheet.show(this, url));
            servers.addView(row);
        }
    }

    private static String lanAddress() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.getName().startsWith("wlan")) continue;
                for (InetAddress a : Collections.list(n.getInetAddresses())) {
                    if (a instanceof Inet4Address) return a.getHostAddress();
                }
            }
        } catch (SocketException ignored) {
            // No network information available.
        }
        return "—";
    }
}
