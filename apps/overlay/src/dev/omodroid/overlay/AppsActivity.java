package dev.omodroid.overlay;

import android.app.Activity;
import android.app.Dialog;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AppsActivity extends Activity {
    private static final String CLOSED_AT = Recents.CLOSED_AT;

    private final List<App> apps = new ArrayList<>();
    private final AppAdapter adapter = new AppAdapter();
    private View empty;
    private View closeAll;
    private SharedPreferences prefs;

    private static final class App {
        final String packageName;
        final String activityName;
        final String label;
        final Drawable icon;
        Drawable tile;
        boolean open;

        App(String packageName, String activityName, String label, Drawable icon) {
            this.packageName = packageName;
            this.activityName = activityName;
            this.label = label;
            this.icon = icon;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_apps);
        prefs = getSharedPreferences("overlay", MODE_PRIVATE);
        empty = findViewById(R.id.empty);
        closeAll = findViewById(R.id.close_all);
        findViewById(R.id.close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        closeAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                for (App app : apps) {
                    stop(app);
                }
                Toast.makeText(AppsActivity.this, R.string.closed_all, Toast.LENGTH_SHORT).show();
                load();
            }
        });
        GridView grid = findViewById(R.id.grid);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                launch(apps.get(position));
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                showActions(view.findViewById(R.id.icon), apps.get(position));
                return true;
            }
        });
        OverlayService.start(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        LauncherBackground.apply(getWindow().getDecorView());
        load();
    }

    private void load() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, Long> resumed = lastResumedSinceBoot();
        apps.clear();
        for (ResolveInfo info : pm.queryIntentActivities(query, 0)) {
            String pkg = info.activityInfo.packageName;
            boolean system = (info.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (system || pkg.equals(getPackageName())) {
                continue;
            }
            App app = new App(pkg, info.activityInfo.name, info.loadLabel(pm).toString(), info.loadIcon(pm));
            Long last = resumed.get(pkg);
            app.open = last != null && last > prefs.getLong(CLOSED_AT + pkg, 0);
            apps.add(app);
        }
        final Collator collator = Collator.getInstance(new Locale("tr"));
        Collections.sort(apps, new Comparator<App>() {
            @Override
            public int compare(App a, App b) {
                return collator.compare(a.label, b.label);
            }
        });
        adapter.notifyDataSetChanged();
        empty.setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
        closeAll.setVisibility(apps.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Apps cannot list other processes, so "open" means resumed since boot and not closed here since. */
    private Map<String, Long> lastResumedSinceBoot() {
        Map<String, Long> last = new HashMap<>();
        UsageStatsManager usage = getSystemService(UsageStatsManager.class);
        long now = System.currentTimeMillis();
        UsageEvents events = usage.queryEvents(now - SystemClock.elapsedRealtime(), now);
        UsageEvents.Event event = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                last.put(event.getPackageName(), event.getTimeStamp());
            }
        }
        return last;
    }

    /** Ends the app's background processes. An app with a foreground service, such as one playing media, keeps running. */
    private void stop(App app) {
        startService(new Intent(this, OverlayService.class).setAction(OverlayService.ACTION_CLOSE_APP).putExtra(OverlayService.EXTRA_PACKAGE, app.packageName));
        prefs.edit().putLong(CLOSED_AT + app.packageName, System.currentTimeMillis()).apply();
    }

    private void launch(App app) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(app.packageName, app.activityName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(intent);
            startService(new Intent(this, OverlayService.class)
                    .setAction(OverlayService.ACTION_APP_OPENED)
                    .putExtra(OverlayService.EXTRA_PACKAGE, app.packageName));
            finish();
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show();
        }
    }

    /** A popup under the tile with the app's actions, on the launcher's popup colour. */
    private void showActions(View tile, final App app) {
        View content = LayoutInflater.from(this).inflate(R.layout.app_popup, null);
        final PopupWindow popup = new PopupWindow(content, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        content.findViewById(R.id.uninstall).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                popup.dismiss();
                confirmUninstall(app);
            }
        });
        content.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        popup.showAsDropDown(tile, (tile.getWidth() - content.getMeasuredWidth()) / 2, 0);
    }

    private void confirmUninstall(final App app) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.confirm_uninstall);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        ((TextView) dialog.findViewById(R.id.title)).setText(getString(R.string.uninstall_title, app.label));
        dialog.findViewById(R.id.cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.findViewById(R.id.confirm).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                uninstall(app);
            }
        });
        dialog.show();
    }

    /** Android shows its own confirmation too: only a privileged app may remove another without it. The list reloads on return. */
    private void uninstall(App app) {
        try {
            startActivity(new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.uninstall_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private final class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return apps.size();
        }

        @Override
        public App getItem(int position) {
            return apps.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView != null ? convertView : LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app, parent, false);
            final App app = getItem(position);
            if (app.tile == null) {
                app.tile = Tiles.tile(getResources(), app.icon);
            }
            ((ImageView) view.findViewById(R.id.icon)).setImageDrawable(app.tile);
            ((TextView) view.findViewById(R.id.label)).setText(app.label);
            View stopButton = view.findViewById(R.id.stop);
            stopButton.setVisibility(app.open ? View.VISIBLE : View.GONE);
            stopButton.setContentDescription(getString(R.string.close_app, app.label));
            stopButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    stop(app);
                    Toast.makeText(AppsActivity.this, getString(R.string.closed_one, app.label), Toast.LENGTH_SHORT).show();
                    load();
                }
            });
            return view;
        }
    }
}
