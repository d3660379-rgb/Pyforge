package com.pyforge.app.ui;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pyforge.app.App;
import com.pyforge.app.Prefs;
import com.pyforge.app.R;
import com.pyforge.app.runtime.Projects;
import com.pyforge.app.runtime.Terminal;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public final class WorkspaceFragment extends TickingFragment {
    private static final String[] MACROS = {"pip install requests", "pip install pyTelegramBotAPI",
            "pip install flask", "pip install django", "pip install aiohttp", "pip install beautifulsoup4",
            "pip list", "git clone ", "python -V", "ls -la", "clear"};

    private final ActivityResultLauncher<String[]> importer = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::importFile);
    private Ui.LogBinder binder;
    private TextView cwd, status;
    private LinearLayout files;
    private View terminalPane, projectsPane;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        View v = inflater.inflate(R.layout.fragment_workspace, parent, false);
        terminalPane = v.findViewById(R.id.terminal_pane);
        projectsPane = v.findViewById(R.id.projects_pane);
        files = v.findViewById(R.id.files);
        cwd = v.findViewById(R.id.cwd);
        status = v.findViewById(R.id.terminal_status);
        TextView output = v.findViewById(R.id.output);
        ScrollView scroll = v.findViewById(R.id.scroll);
        binder = new Ui.LogBinder(output, scroll);

        MaterialButtonToggleGroup tabs = v.findViewById(R.id.tabs);
        tabs.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            boolean terminal = id == R.id.tab_terminal;
            terminalPane.setVisibility(terminal ? View.VISIBLE : View.GONE);
            projectsPane.setVisibility(terminal ? View.GONE : View.VISIBLE);
            if (!terminal) listFiles();
        });

        EditText input = v.findViewById(R.id.input);
        Runnable send = () -> {
            terminal().submit(input.getText().toString());
            input.setText("");
            tick();
        };
        v.findViewById(R.id.send).setOnClickListener(b -> {
            Ui.haptic(b);
            send.run();
        });
        input.setOnEditorActionListener((view, action, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (action != EditorInfo.IME_ACTION_SEND && !enter) return false;
            send.run();
            return true;
        });
        v.findViewById(R.id.ctrl_c).setOnClickListener(b -> {
            Ui.haptic(b);
            terminal().interrupt();
        });
        v.findViewById(R.id.kill).setOnClickListener(b -> {
            Ui.haptic(b);
            terminal().stop();
        });

        // Tapping a macro fills the line and runs it; "git clone " waits for the URL.
        LinearLayout macros = v.findViewById(R.id.macros);
        for (String macro : MACROS) {
            MaterialButton chip = (MaterialButton) inflater.inflate(R.layout.item_chip, macros, false);
            chip.setText(macro.trim());
            chip.setOnClickListener(b -> {
                Ui.haptic(b);
                input.setText(macro);
                input.setSelection(macro.length());
                if (!macro.endsWith(" ") && !terminal().isBusy()) send.run();
            });
            macros.addView(chip);
        }

        LinearLayout templates = v.findViewById(R.id.templates);
        String[] names = getResources().getStringArray(R.array.templates);
        for (int i = 0; i < Projects.TEMPLATES.length; i++) {
            String template = Projects.TEMPLATES[i];
            MaterialButton button = (MaterialButton) inflater.inflate(R.layout.item_file, templates, false);
            button.setText("+ " + names[i]);
            button.setOnClickListener(b -> {
                Ui.haptic(b);
                createAndOpen(this, template);
            });
            templates.addView(button);
        }
        v.findViewById(R.id.new_file).setOnClickListener(b -> newFile());
        v.findViewById(R.id.import_file).setOnClickListener(b -> importer.launch(new String[]{"*/*"}));

        if (new Prefs(requireContext()).isNovice() && terminal().log.size() == 0) {
            terminal().log.add(getString(R.string.terminal_hint));
        }
        return v;
    }

    private Terminal terminal() { return app().processes().terminal(); }

    @Override
    protected long interval() { return 300; }

    @Override
    protected void tick() {
        binder.bind(terminal().log);
        boolean busy = terminal().isBusy();
        status.setText(busy
                ? getString(R.string.process_running, terminal().busySeconds(), terminal().command())
                : getString(R.string.process_none));
        status.setTextColor(requireContext().getColor(busy ? R.color.forge_cyan : R.color.forge_muted));
        cwd.setText((terminal().isBusy() ? "● " : "") + terminal().cwd().getName() + " $");
    }

    @Override
    public void onResume() {
        super.onResume();
        listFiles();
    }

    static void createAndOpen(Fragment host, String template) {
        try {
            File main = Projects.create(host.requireContext(),
                    App.get(host.requireContext()).runtime().projectsDir(), template);
            open(host, main);
        } catch (IOException e) {
            Toast.makeText(host.requireContext(), e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static void open(Fragment host, File file) {
        host.startActivity(new Intent(host.requireContext(), EditorActivity.class)
                .putExtra(EditorActivity.EXTRA_PATH, file.getAbsolutePath()));
    }

    private void listFiles() {
        if (files == null) return;
        files.removeAllViews();
        File root = app().runtime().projectsDir();
        List<File> all = Projects.files(root);
        for (File file : all) {
            MaterialButton row = (MaterialButton) getLayoutInflater().inflate(R.layout.item_file, files, false);
            row.setText(file.getAbsolutePath().substring(root.getAbsolutePath().length() + 1));
            row.setOnClickListener(b -> open(this, file));
            row.setOnLongClickListener(b -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setMessage(getString(R.string.delete_file, row.getText()))
                        .setPositiveButton(android.R.string.ok, (d, w) -> {
                            file.delete();
                            File parent = file.getParentFile();
                            // delete() succeeds on a folder only when it is empty.
                            if (parent != null && !parent.equals(root)) parent.delete();
                            listFiles();
                        })
                        .setNegativeButton(android.R.string.cancel, null).show();
                return true;
            });
            files.addView(row);
        }
    }

    private void newFile() {
        EditText name = new EditText(requireContext());
        name.setHint("project/main.py");
        name.setSingleLine();
        new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.new_file).setView(name)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    File file = Projects.resolve(app().runtime().projectsDir(), name.getText().toString());
                    if (file == null || file.isDirectory()) {
                        Toast.makeText(requireContext(), R.string.bad_name, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        if (!file.exists()) Projects.write(file, new byte[0]);
                        open(this, file);
                    } catch (IOException e) {
                        Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void importFile(Uri uri) {
        if (uri == null) return;
        String name = "imported.py";
        try (Cursor c = requireContext().getContentResolver()
                .query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) name = c.getString(0);
        }
        File file = Projects.resolve(app().runtime().projectsDir(), "imported/" + new File(name).getName());
        try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
            if (file == null || in == null) throw new IOException(getString(R.string.bad_name));
            if (file.exists()) throw new IOException(getString(R.string.file_exists, file.getName()));
            Projects.write(file, Projects.readAll(in));
            listFiles();
        } catch (IOException e) {
            Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
