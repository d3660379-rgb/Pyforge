package com.pyforge.app.runtime;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Projects {
    /** Asset folder names under assets/templates. */
    public static final String[] TEMPLATES = {"telegram_bot", "web_server", "flask_site", "parser", "hello"};

    private Projects() { }

    public static File create(Context context, File root, String template) throws IOException {
        File dir = new File(root, template);
        for (int n = 2; dir.exists(); n++) dir = new File(root, template + "_" + n);
        if (!dir.mkdirs()) throw new IOException("Cannot create " + dir);
        String base = "templates/" + template;
        String[] names = context.getAssets().list(base);
        if (names == null || names.length == 0) throw new IOException("No template " + template);
        for (String name : names) {
            try (InputStream in = context.getAssets().open(base + "/" + name)) {
                write(new File(dir, name), readAll(in));
            }
        }
        return new File(dir, "main.py");
    }

    public static List<File> files(File root) {
        List<File> out = new ArrayList<>();
        collect(root, out, 0);
        return out;
    }

    private static void collect(File dir, List<File> out, int depth) {
        File[] children = dir.listFiles();
        if (children == null || depth > 4) return;
        Arrays.sort(children);
        for (File child : children) {
            if (out.size() >= 500) return;
            if (child.getName().startsWith(".") || child.getName().equals("__pycache__")) continue;
            if (child.isDirectory()) collect(child, out, depth + 1);
            else out.add(child);
        }
    }

    /** @return the file for a user-typed relative path, or null when it would leave the root. */
    public static File resolve(File root, String path) {
        try {
            File file = new File(root, path.trim());
            return file.getCanonicalPath().startsWith(root.getCanonicalPath() + File.separator) ? file : null;
        } catch (IOException e) {
            return null;
        }
    }

    public static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) {
            out.write(buffer, 0, n);
            if (out.size() > 2_000_000) throw new IOException("File is larger than 2 MB");
        }
        return out.toByteArray();
    }

    public static String read(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return new String(readAll(in), StandardCharsets.UTF_8);
        }
    }

    public static void write(File file, byte[] data) throws IOException {
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        File temp = new File(file.getPath() + ".tmp");
        try (OutputStream out = new FileOutputStream(temp)) {
            out.write(data);
        }
        if (!temp.renameTo(file)) throw new IOException("Cannot save " + file);
    }
}
