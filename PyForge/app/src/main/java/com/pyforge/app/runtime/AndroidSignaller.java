package com.pyforge.app.runtime;

import com.pyforge.app.core.ProcessRunner;

import java.lang.reflect.Field;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** java.lang.Process has no public pid() on Android, so it is read from the implementation. */
public final class AndroidSignaller implements ProcessRunner.Signaller {
    public static int pid(Process process) {
        try {
            Field field = process.getClass().getDeclaredField("pid");
            field.setAccessible(true);
            return field.getInt(process);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Matcher m = Pattern.compile("pid=(\\d+)").matcher(process.toString());
            return m.find() ? Integer.parseInt(m.group(1)) : -1;
        }
    }

    @Override
    public void send(Process process, int signal) {
        int pid = pid(process);
        if (pid > 0) android.os.Process.sendSignal(pid, signal);
        else process.destroy();
    }
}
