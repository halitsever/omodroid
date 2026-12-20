package dev.omodroid.overlay;

import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The owner's own apps brought to the front since boot, newest first, without ones closed from the overlay since. */
final class Recents {
    static final String CLOSED_AT = "closed_at_";

    static final class Entry {
        final String packageName;
        final Intent launch;
        final ResolveInfo activity;
        final CharSequence label;
        final boolean sideloaded;
        final String cacheKey;

        Entry(String packageName, Intent launch, ResolveInfo activity, CharSequence label, boolean sideloaded, String cacheKey) {
            this.packageName = packageName;
            this.launch = launch;
            this.activity = activity;
            this.label = label;
            this.sideloaded = sideloaded;
            this.cacheKey = cacheKey;
        }
    }

    final List<Entry> entries = new ArrayList<>();
    /** The app in front right now, which may be the launcher. */
    String front;

    static Recents load(Context context, SharedPreferences prefs, int max) {
        Recents recents = new Recents();
        UsageStatsManager usage = context.getSystemService(UsageStatsManager.class);
        long now = System.currentTimeMillis();
        UsageEvents events = usage.queryEvents(now - SystemClock.elapsedRealtime(), now);
        UsageEvents.Event event = new UsageEvents.Event();
        final Map<String, Long> last = new HashMap<>();
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                last.put(event.getPackageName(), event.getTimeStamp());
                recents.front = event.getPackageName();
            }
        }

        List<String> packages = new ArrayList<>(last.keySet());
        Collections.sort(packages, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Long.compare(last.get(b), last.get(a));
            }
        });

        PackageManager pm = context.getPackageManager();
        ResolveInfo home = pm.resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        String homePackage = home != null ? home.activityInfo.packageName : null;
        for (String pkg : packages) {
            if (recents.entries.size() == max) {
                break;
            }
            if (pkg.equals(context.getPackageName()) || pkg.equals(homePackage) || last.get(pkg) <= prefs.getLong(CLOSED_AT + pkg, 0)) {
                continue;
            }
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            ResolveInfo activity = launch != null ? pm.resolveActivity(launch, 0) : null;
            if (activity == null) {
                continue;
            }
            ApplicationInfo app = activity.activityInfo.applicationInfo;
            // Chery's own apps come to the front on their own all the time, so they would crowd out the owner's.
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            long updated;
            try {
                updated = pm.getPackageInfo(pkg, 0).lastUpdateTime;
            } catch (PackageManager.NameNotFoundException e) {
                continue;
            }
            recents.entries.add(new Entry(pkg, launch, activity, activity.loadLabel(pm), true, pkg + "@" + updated));
        }
        return recents;
    }
}
