package dev.omodroid.overlay;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.provider.Settings;
import android.view.View;

/**
 * The unit has no wallpaper service: the Chery launcher draws one of its own pictures, chosen in a system setting.
 * This shows the same picture, read from the launcher at runtime, so a change in Settings reaches these screens too.
 */
final class LauncherBackground {
    private static final String LAUNCHER = "com.chery.launcher";
    private static final String SETTING = "com.chery.launcher.wallpaper";
    private static final int FALLBACK = 0xFF10121D;

    private LauncherBackground() {
    }

    static void apply(View view) {
        Context context = view.getContext();
        int choice = Settings.System.getInt(context.getContentResolver(), SETTING, 1);
        try {
            Resources launcher = context.getPackageManager().getResourcesForApplication(LAUNCHER);
            int id = launcher.getIdentifier(choice == 2 ? "bg_2" : "bg_1", "mipmap", LAUNCHER);
            if (id != 0) {
                view.setBackground(launcher.getDrawable(id, null));
                return;
            }
        } catch (PackageManager.NameNotFoundException | Resources.NotFoundException e) {
            // Falls through to the plain colour below.
        }
        view.setBackgroundColor(FALLBACK);
    }
}
