package com.noor.dafq;

import android.app.Application;
import android.content.Intent;
import android.os.Build;
import android.os.Process;

import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class App extends Application {
    static final ExecutorService io = Executors.newFixedThreadPool(4);

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 28 && Application.getProcessName().endsWith(":crash")) return;
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                String head = "Dafq " + BuildConfigInfo.version(this) + " | Android " + Build.VERSION.RELEASE + " | " + Build.MANUFACTURER + " " + Build.MODEL + " | " + t.getName() + "\n\n";
                try (FileOutputStream o = new FileOutputStream(CrashActivity.file(this))) {
                    o.write((head + sw).getBytes(StandardCharsets.UTF_8));
                }
                startActivity(new Intent(this, CrashActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                Process.killProcess(Process.myPid());
                System.exit(10);
            } catch (Throwable ignored) {
                if (previous != null) previous.uncaughtException(t, e);
            }
        });
        Store.init(this);
    }
}
