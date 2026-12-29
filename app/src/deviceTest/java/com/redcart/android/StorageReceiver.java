package com.redcart.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Base64;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** Prepares the storage of the app for a device test, before the app starts. */
public final class StorageReceiver extends BroadcastReceiver {
    private static final int READY = 1;
    /** What a test can replace, by the name of the file. */
    private static final String[] FILES = {"cart", "searches", "guide"};

    @Override public void onReceive(Context context, Intent intent) {
        File folder = context.getFilesDir();
        for (String name : FILES) {
            String content = intent.getStringExtra(name);
            try {
                if (content != null) Files.write(new File(folder, name).toPath(), Base64.decode(content, Base64.DEFAULT));
            } catch (IOException e) {
                throw new IllegalStateException("the " + name + " of the test cannot be written", e);
            }
        }
        if (intent.getBooleanExtra("read_only", false) && !folder.setWritable(false)) {
            throw new IllegalStateException("the folder of the cart is still writable");
        }
        setResultCode(READY);
    }
}
