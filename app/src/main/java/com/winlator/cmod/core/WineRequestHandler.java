package com.winlator.cmod.core;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import com.winlator.cmod.agvn.AgvnLoopback;
import com.winlator.cmod.agvn.AgvnWinePort;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.Executors;

/** AGVN: Android's side of what Wine asks; the port, its requests and their limits are {@link AgvnWinePort}'s. */
public class WineRequestHandler implements AgvnWinePort.Phone {
    private final Context context;
    private volatile ServerSocket serverSocket;

    public WineRequestHandler(Context context) {
        this.context = context;
    }

    /** {@code envVars}: what Wine was started with; the port opens only when Wine will use it. */
    public void start(EnvVars envVars) {
        AgvnWinePort port = new AgvnWinePort(envVars, this);
        if (!port.wanted()) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                serverSocket = new ServerSocket(AgvnWinePort.PORT, 0, AgvnLoopback.address());
                port.serve(serverSocket);
            } catch (IOException e) {
                Log.w("WineRequestHandler", "The port for Wine's requests did not open", e);
            }
        });
    }

    public void stop() {
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
            }
        }
    }

    @Override
    public void openPage(String url) {
        context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    @Override
    public void copy(String text) {
        ClipboardManager clipboardManager = (ClipboardManager)context.getSystemService(Context.CLIPBOARD_SERVICE);
        clipboardManager.setPrimaryClip(ClipData.newPlainText("", text));
    }

    @Override
    public CharSequence copied() {
        ClipboardManager clipboardManager = (ClipboardManager)context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clipData = clipboardManager.getPrimaryClip();
        return clipData != null ? clipData.getItemAt(0).getText() : null;
    }
}
