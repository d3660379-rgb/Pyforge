package com.pyforge.app.core;

import java.util.regex.Pattern;

public final class Ansi {
    private static final Pattern CODES = Pattern.compile("\u001B\\[[0-9;?]*[ -/]*[@-~]");

    private Ansi() { }

    public static String strip(String s) { return CODES.matcher(s).replaceAll(""); }
}
