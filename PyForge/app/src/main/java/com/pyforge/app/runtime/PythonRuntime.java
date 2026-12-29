package com.pyforge.app.runtime;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Unpacks the standard library and builds the isolated environment. */
public final class PythonRuntime {
    private final Context context;
    private final File home;
    private final File userBase;

    public PythonRuntime(Context context) {
        this.context = context.getApplicationContext();
        home = new File(context.getFilesDir(), "python");
        userBase = new File(context.getFilesDir(), "pyuser");
    }

    public String executable() {
        return context.getApplicationInfo().nativeLibraryDir + "/libpython3.so";
    }

    public File projectsDir() {
        File dir = new File(context.getFilesDir(), "projects");
        dir.mkdirs();
        return dir;
    }

    /** Safe to call from any background thread; extracts only when the bundle changed. */
    public synchronized void ensureInstalled() throws IOException {
        if (!new File(executable()).exists()) {
            throw new IOException("libpython3.so is missing from the APK (arm64-v8a only). See README_BUILD.md");
        }
        String stamp = readAsset("python.stamp");
        File marker = new File(home, ".stamp");
        if (marker.exists() && stamp.equals(read(marker))) return;
        delete(home);
        if (!home.mkdirs()) throw new IOException("Cannot create " + home);
        String root = home.getCanonicalPath() + File.separator;
        byte[] buffer = new byte[1 << 16];
        try (ZipInputStream zip = new ZipInputStream(context.getAssets().open("python.zip"))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                File out = new File(home, entry.getName());
                if (!out.getCanonicalPath().startsWith(root)) throw new IOException("Bad entry " + entry.getName());
                if (entry.isDirectory()) { out.mkdirs(); continue; }
                out.getParentFile().mkdirs();
                try (OutputStream os = new FileOutputStream(out)) {
                    int n;
                    while ((n = zip.read(buffer)) > 0) os.write(buffer, 0, n);
                }
            }
        }
        try (OutputStream os = new FileOutputStream(marker)) {
            os.write(stamp.getBytes(StandardCharsets.UTF_8));
        }
    }

    public Map<String, String> environment() {
        File files = context.getFilesDir();
        File tmp = context.getCacheDir();
        userBase.mkdirs();
        Map<String, String> env = new HashMap<>();
        // Skip OpenSSL CPU probing: it executes instructions that raise SIGILL on some devices.
        env.put("OPENSSL_armcap", "0");
        env.put("PYTHONHOME", home.getAbsolutePath());
        env.put("PYTHONPATH", projectsDir().getAbsolutePath());
        env.put("PYTHONUSERBASE", userBase.getAbsolutePath());
        env.put("PYTHONUNBUFFERED", "1");
        env.put("PYTHONIOENCODING", "utf-8");
        // home/lib first: it holds the stable-ABI libpython3.so, which shares its name with our launcher.
        env.put("LD_LIBRARY_PATH", home.getAbsolutePath() + "/lib:" + context.getApplicationInfo().nativeLibraryDir);
        env.put("HOME", files.getAbsolutePath());
        env.put("TMPDIR", tmp.getAbsolutePath());
        env.put("SSL_CERT_FILE", home.getAbsolutePath() + "/etc/cacert.pem");
        env.put("PIP_USER", "1");
        env.put("PIP_DISABLE_PIP_VERSION_CHECK", "1");
        env.put("AIOHTTP_NO_EXTENSIONS", "1");
        env.put("MULTIDICT_NO_EXTENSIONS", "1");
        env.put("YARL_NO_EXTENSIONS", "1");
        return env;
    }

    private String readAsset(String name) throws IOException {
        try (InputStream in = context.getAssets().open(name)) {
            return firstLine(in);
        }
    }

    private static String read(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return firstLine(in);
        }
    }

    private static String firstLine(InputStream in) throws IOException {
        String line = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).readLine();
        return line == null ? "" : line.trim();
    }

    private static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) delete(child);
        file.delete();
    }
}
