package com.pyforge.app.core;

import java.util.ArrayList;
import java.util.List;

/** Shell-like tokenizer and the mapping of terminal commands onto the bundled Python. */
public final class CommandLine {
    private CommandLine() { }

    public static List<String> split(String input) {
        List<String> out = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        char quote = 0;
        boolean open = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
                else word.append(c);
            } else if (c == '"' || c == '\'') {
                quote = c;
                open = true;
            } else if (Character.isWhitespace(c)) {
                if (open || word.length() > 0) out.add(word.toString());
                word.setLength(0);
                open = false;
            } else {
                word.append(c);
            }
        }
        if (open || word.length() > 0) out.add(word.toString());
        return out;
    }

    /** Builds argv. python/pip/git go to the bundled interpreter, the rest to the system shell. */
    public static List<String> resolve(String input, String python) {
        List<String> words = split(input);
        List<String> argv = new ArrayList<>();
        if (words.isEmpty()) return argv;
        String head = words.get(0);
        List<String> rest = words.subList(1, words.size());
        if (head.equals("python") || head.equals("python3")) {
            argv.add(python);
            argv.add("-u");
            if (rest.isEmpty()) argv.add("-i");
            argv.addAll(rest);
        } else if (head.equals("pip") || head.equals("pip3")) {
            argv.add(python);
            argv.add("-u");
            argv.add("-m");
            argv.add("pip");
            argv.addAll(rest);
        } else if (head.equals("git")) {
            argv.add(python);
            argv.add("-u");
            argv.add("-m");
            argv.add("pfgit");
            argv.addAll(rest);
        } else {
            argv.add("/system/bin/sh");
            argv.add("-c");
            argv.add(input);
        }
        return argv;
    }
}
