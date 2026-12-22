package com.noor.dafq;

import android.app.Application;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class App extends Application {
    static final ExecutorService io = Executors.newFixedThreadPool(4);

    @Override
    public void onCreate() {
        super.onCreate();
        Store.init(this);
    }
}
