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

    @Override public void onReceive(Context context, Intent intent) {
        File folder = context.getFilesDir();
        String cart = intent.getStringExtra("cart");
        try {
            if (cart != null) Files.write(new File(folder, "cart").toPath(), Base64.decode(cart, Base64.DEFAULT));
        } catch (IOException e) {
            throw new IllegalStateException("the cart of the test cannot be written", e);
        }
        if (intent.getBooleanExtra("read_only", false) && !folder.setWritable(false)) {
            throw new IllegalStateException("the folder of the cart is still writable");
        }
        setResultCode(READY);
    }
}
