package com.pyforge.app.ui;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.pyforge.app.App;
import com.pyforge.app.R;
import com.pyforge.app.runtime.ProcStats;
import com.pyforge.app.runtime.ProcessManager;
import com.pyforge.app.runtime.ScriptInstance;
import com.pyforge.app.widget.PulseDotView;

import java.util.Locale;

final class InstanceAdapter extends RecyclerView.Adapter<InstanceAdapter.Holder> {
    private final Fragment host;
    private final ProcessManager processes;

    InstanceAdapter(Fragment host) {
        this.host = host;
        this.processes = App.get(host.requireContext()).processes();
        setHasStableIds(true);
    }

    @Override
    public int getItemCount() { return processes.instances().size(); }

    @Override
    public long getItemId(int position) { return processes.instances().get(position).id.hashCode(); }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_instance, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        final ScriptInstance s = processes.instances().get(position);
        h.name.setText(s.name());
        boolean active = s.isActive();
        int color = s.state() == ScriptInstance.State.RUNNING ? R.color.forge_orange
                : s.state() == ScriptInstance.State.CRASHED ? R.color.forge_error
                : active ? R.color.forge_cyan : R.color.forge_stroke;
        h.dot.setState(h.itemView.getContext().getColor(color), active);
        String info = h.itemView.getResources().getStringArray(R.array.states)[s.state().ordinal()];
        if (s.pid() > 0) {
            long seconds = s.uptimeMs() / 1000;
            info += String.format(Locale.ROOT, "  PID %d  %02d:%02d:%02d  %d MB", s.pid(),
                    seconds / 3600, seconds / 60 % 60, seconds % 60, ProcStats.rssMb(s.pid()));
        } else if (s.state() == ScriptInstance.State.CRASHED) {
            info += "  (" + s.exitCode() + ")";
        }
        h.info.setText(info);
        String tail = s.log.tail(6);
        h.log.setText(tail);
        h.log.setVisibility(tail.isEmpty() ? View.GONE : View.VISIBLE);
        h.start.setEnabled(!active);
        h.stop.setEnabled(active && s.state() != ScriptInstance.State.STOPPING);
        h.auto.setOnCheckedChangeListener(null);
        h.auto.setChecked(s.autoRestart());
        h.auto.setOnCheckedChangeListener((b, on) -> {
            Ui.haptic(b);
            processes.setAutoRestart(s, on);
        });
        h.open.setVisibility(s.port() > 0 ? View.VISIBLE : View.GONE);
        h.open.setText(host.getString(R.string.open_port, s.port()));
        h.open.setOnClickListener(v -> PreviewSheet.show(host, "http://localhost:" + s.port() + "/"));
        h.start.setOnClickListener(v -> {
            Ui.haptic(v);
            processes.start(s);
            notifyDataSetChanged();
        });
        h.stop.setOnClickListener(v -> {
            Ui.haptic(v);
            processes.stop(s);
            notifyDataSetChanged();
        });
        h.restart.setOnClickListener(v -> {
            Ui.haptic(v);
            processes.restart(s);
            notifyDataSetChanged();
        });
        View.OnClickListener openLog = v -> host.startActivity(
                new Intent(host.requireContext(), LogActivity.class).putExtra(LogActivity.EXTRA_ID, s.id));
        h.log.setOnClickListener(openLog);
        h.name.setOnClickListener(openLog);
        h.remove.setOnClickListener(v -> new MaterialAlertDialogBuilder(v.getContext())
                .setMessage(host.getString(R.string.remove_card, s.name()))
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    processes.remove(s);
                    notifyDataSetChanged();
                })
                .setNegativeButton(android.R.string.cancel, null).show());
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final PulseDotView dot;
        final TextView name, info, log;
        final MaterialButton start, stop, restart, open, remove;
        final MaterialSwitch auto;

        Holder(View v) {
            super(v);
            dot = v.findViewById(R.id.dot);
            name = v.findViewById(R.id.name);
            info = v.findViewById(R.id.info);
            log = v.findViewById(R.id.log);
            start = v.findViewById(R.id.start);
            stop = v.findViewById(R.id.stop);
            restart = v.findViewById(R.id.restart);
            open = v.findViewById(R.id.open);
            remove = v.findViewById(R.id.remove);
            auto = v.findViewById(R.id.auto);
        }
    }
}
