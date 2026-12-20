package com.halitsever.exhaustsound;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

/** Keeps the sound playing while the screen shows other apps. */
public class ExhaustService extends Service {
    static final String PREFS = "exhaust";
    static final String PREF_ON = "on";
    static final String PREF_PROFILE = "profile";
    private static final String CHANNEL = "exhaust";

    static volatile boolean running;
    private ExhaustSound sound;

    static boolean isOn(Context context) {
        return context.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(PREF_ON, false);
    }

    static String profile(Context context) {
        return Profile.of(context.getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_PROFILE, Profile.RS6)).id;
    }

    static void setProfile(Context context, String id) {
        context.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(PREF_PROFILE, id).apply();
        ExhaustSound.profileId = id;
    }

    static void setOn(Context context, boolean on) {
        context.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(PREF_ON, on).apply();
        Intent intent = new Intent(context, ExhaustService.class);
        if (on) {
            context.startForegroundService(intent);
        } else {
            context.stopService(intent);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_exhaust)
                .setContentTitle(getString(R.string.notification_title))
                .setContentIntent(open)
                .setOngoing(true)
                .build();
        startForeground(1, notification);
        sound = new ExhaustSound(this);
        sound.start();
        running = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (sound != null) {
            sound.stop();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
