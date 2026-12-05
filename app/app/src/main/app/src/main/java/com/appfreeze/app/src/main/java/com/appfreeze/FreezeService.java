package com.appfreeze;

import android.net.VpnService;
import android.content.Intent;
import android.os.ParcelFileDescriptor;
import android.os.Build;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;

import java.io.FileInputStream;

public class FreezeService extends VpnService {

    private ParcelFileDescriptor vpnInterface;
    private Thread worker;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        createNotification();

        startForeground(1, new Notification.Builder(this, "appfreeze")
                .setContentTitle("AppFreeze Active")
                .setContentText("Protecting your digital focus")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .build());

        try {
            Builder builder = new Builder();

            builder.setSession("AppFreeze");
            builder.addAddress("10.0.0.2", 32);
            builder.addRoute("0.0.0.0", 0);

            String packageName = intent.getStringExtra("package");

            if (packageName != null) {
                builder.addAllowedApplication(packageName);
            }

            vpnInterface = builder.establish();

            if (vpnInterface != null) {
                worker = new Thread(() -> {
                    try {
                        FileInputStream input =
                                new FileInputStream(
                                        vpnInterface.getFileDescriptor());

                        byte[] buffer = new byte[32767];

                        while (!Thread.currentThread().isInterrupted()) {
                            input.read(buffer);
                        }

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });

                worker.start();
            }

        } catch (Exception e) {
            e.printStackTrace();
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    private void createNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel =
                    new NotificationChannel(
                            "appfreeze",
                            "AppFreeze Service",
                            NotificationManager.IMPORTANCE_LOW);

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        if (worker != null) worker.interrupt();

        try {
            if (vpnInterface != null) vpnInterface.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        super.onDestroy();
    }
}
