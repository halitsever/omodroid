package dev.omodroid.wallpaper;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import java.io.IOException;
import java.io.OutputStream;

/** Installs a rebuilt overlay as an update of the one preinstalled under /vendor/overlay. */
final class OverlayInstaller {
    static final String PACKAGE = "dev.omodroid.wallpaper.launcher";

    interface Listener {
        void onInstalled();

        void onCancelled();

        void onFailed(String message);
    }

    private final Activity activity;
    private final Listener listener;
    private final String action;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm != null) {
                    activity.startActivity(confirm);
                }
            } else if (status == PackageInstaller.STATUS_SUCCESS) {
                listener.onInstalled();
            } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                listener.onCancelled();
            } else {
                listener.onFailed(String.valueOf(intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)));
            }
        }
    };

    OverlayInstaller(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        action = activity.getPackageName() + ".INSTALL_RESULT";
        activity.registerReceiver(receiver, new IntentFilter(action));
    }

    /** Android 10 takes an overlay for another vendor's app only from a system partition, or as an update of one there. */
    boolean isSetUp() {
        try {
            ApplicationInfo info = activity.getPackageManager().getApplicationInfo(PACKAGE, 0);
            return (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    void install(byte[] apk) throws IOException {
        PackageInstaller installer = activity.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(PACKAGE);
        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (OutputStream out = session.openWrite("overlay.apk", 0, apk.length)) {
                out.write(apk);
                session.fsync(out);
            }
            Intent result = new Intent(action).setPackage(activity.getPackageName());
            PendingIntent pending = PendingIntent.getBroadcast(activity, id, result, PendingIntent.FLAG_UPDATE_CURRENT);
            session.commit(pending.getIntentSender());
        }
    }

    void release() {
        activity.unregisterReceiver(receiver);
    }
}
