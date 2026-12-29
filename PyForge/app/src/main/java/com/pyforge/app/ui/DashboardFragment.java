package com.pyforge.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.pyforge.app.Prefs;
import com.pyforge.app.R;
import com.pyforge.app.billing.FeatureFlags;
import com.pyforge.app.runtime.ProcStats;
import com.pyforge.app.runtime.ProcessManager;
import com.pyforge.app.runtime.Projects;
import com.pyforge.app.runtime.ScriptInstance;
import com.pyforge.app.widget.GaugeView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class DashboardFragment extends TickingFragment {
    private final ProcStats stats = new ProcStats();
    private InstanceAdapter adapter;
    private GaugeView cpu, ram;
    private TextView telemetry, empty;
    private MaterialSwitch server;
    private int shownCount = -1;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        View v = inflater.inflate(R.layout.fragment_dashboard, parent, false);
        cpu = v.findViewById(R.id.cpu);
        ram = v.findViewById(R.id.ram);
        telemetry = v.findViewById(R.id.telemetry);
        empty = v.findViewById(R.id.empty);
        server = v.findViewById(R.id.server_switch);
        server.setOnClickListener(s -> {
            Ui.haptic(s);
            ServerMode.set(requireActivity(), server.isChecked());
        });
        RecyclerView list = v.findViewById(R.id.instances);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setItemAnimator(null);
        adapter = new InstanceAdapter(this);
        list.setAdapter(adapter);

        // Novices get hints and a one-tap template matching their goal.
        Prefs prefs = new Prefs(requireContext());
        View hints = v.findViewById(R.id.hints);
        hints.setVisibility(prefs.isNovice() ? View.VISIBLE : View.GONE);
        int goal = prefs.goal();
        String template = goal == 0 ? "telegram_bot" : goal == 1 ? "web_server" : goal == 2 ? "parser" : "hello";
        MaterialButton quick = v.findViewById(R.id.quick_template);
        quick.setOnClickListener(b -> {
            Ui.haptic(b);
            WorkspaceFragment.createAndOpen(this, template);
        });
        v.findViewById(R.id.run_many).setOnClickListener(b -> {
            Ui.haptic(b);
            chooseScripts();
        });
        return v;
    }

    /** Starts every checked script with auto-restart and turns on the 24/7 service. */
    private void chooseScripts() {
        File root = app().runtime().projectsDir();
        List<File> scripts = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (File file : Projects.files(root)) {
            if (!file.getName().endsWith(".py")) continue;
            scripts.add(file);
            names.add(file.getAbsolutePath().substring(root.getAbsolutePath().length() + 1));
        }
        if (scripts.isEmpty()) {
            Toast.makeText(requireContext(), R.string.run_many_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean[] checked = new boolean[scripts.size()];
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.run_many)
                .setMultiChoiceItems(names.toArray(new String[0]), checked,
                        (dialog, which, on) -> checked[which] = on)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.run_many_start, (dialog, which) -> start(scripts, checked))
                .show();
    }

    private void start(List<File> scripts, boolean[] checked) {
        if (!isAdded()) return;
        ProcessManager processes = app().processes();
        boolean any = false;
        for (int i = 0; i < checked.length; i++) {
            if (!checked[i]) continue;
            any = true;
            ScriptInstance running = null;
            for (ScriptInstance s : processes.instances()) {
                if (s.script.equals(scripts.get(i)) && s.isActive()) running = s;
            }
            // A script that is already running is left alone.
            ScriptInstance instance = running != null ? running : processes.run(scripts.get(i));
            if (app().features().isEnabled(FeatureFlags.Feature.AUTO_RESTART)) {
                processes.setAutoRestart(instance, true);
            }
        }
        if (any) ServerMode.set(requireActivity(), true);
    }

    @Override
    protected void tick() {
        int percent = stats.cpuPercent(app().processes().instances());
        long[] memory = ProcStats.deviceMemoryMb(requireContext());
        cpu.set(percent, "CPU");
        ram.set((int) (memory[0] * 100 / Math.max(1, memory[1])), "RAM");
        boolean extended = new Prefs(requireContext()).isPro()
                && app().features().isEnabled(FeatureFlags.Feature.EXTENDED_TELEMETRY);
        String text = getString(R.string.active_count, app().processes().activeCount());
        if (extended) {
            long rss = ProcStats.rssMb(android.os.Process.myPid());
            for (com.pyforge.app.runtime.ScriptInstance s : app().processes().instances()) {
                if (s.pid() > 0) rss += ProcStats.rssMb(s.pid());
            }
            text += "\nRAM " + memory[0] + " / " + memory[1] + " MB\nPyForge " + rss + " MB · "
                    + Runtime.getRuntime().availableProcessors() + " cores · "
                    + app().guard().percent() + "% bat";
        }
        telemetry.setText(text);
        server.setChecked(new Prefs(requireContext()).serverMode());
        empty.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        // Rebind in place when the list size is unchanged, so touches are not cancelled.
        if (adapter.getItemCount() == shownCount) adapter.notifyItemRangeChanged(0, shownCount);
        else adapter.notifyDataSetChanged();
        shownCount = adapter.getItemCount();
    }
}
