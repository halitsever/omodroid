package dev.omodroid.overlay;

import android.app.AppOpsManager;
import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Process;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public class OverlayService extends Service {
    static final String ACTION_APP_OPENED = "dev.omodroid.overlay.APP_OPENED";
    static final String ACTION_CLOSE_APP = "dev.omodroid.overlay.CLOSE_APP";
    /** An app that just left the screen is still protected from kills for a second or two, so closing retries. */
    private static final long[] CLOSE_RETRY_MS = {0, 2000, 5000};
    static final String EXTRA_PACKAGE = "package";
    private static final String CHANNEL = "overlay";
    private static final long POLL_MS = 1000;
    private static final int SIZE = 72;
    private static final int MARGIN = 24;
    private static final float IDLE_ALPHA = 0.75f;
    private static final long MENU_TIMEOUT_MS = 8000;
    private static final int MAX_RECENTS = 5;
    private static final int TAP_SLOP = 12;

    private WindowManager windowManager;
    private ImageView button;
    private View menu;
    private WindowManager.LayoutParams menuParams;
    private int menuCenterX;
    private final Map<String, Drawable> tiles = new HashMap<>();
    private int minX;
    private int maxX;
    private int maxY;
    private int rightEdge;
    private int screenHeight;
    private WindowManager.LayoutParams params;
    private SharedPreferences prefs;
    private SystemBars bars;
    private UsageStatsManager usage;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoClose = new Runnable() {
        @Override
        public void run() {
            closeMenu();
        }
    };
    private String fullscreenApp;
    private long lastQuery;

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            checkForeground();
            if (fullscreenApp != null) {
                handler.postDelayed(this, POLL_MS);
            }
        }
    };

    public static void start(Context context) {
        if (Settings.canDrawOverlays(context)) {
            context.startForegroundService(new Intent(context, OverlayService.class));
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_MIN));
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_apps)
                .setContentTitle(getString(R.string.notification_title))
                .setOngoing(true)
                .build();
        startForeground(1, notification);

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        windowManager = getSystemService(WindowManager.class);
        prefs = getSharedPreferences("overlay", MODE_PRIVATE);
        usage = getSystemService(UsageStatsManager.class);
        bars = new SystemBars(this, prefs);
        bars.connect();
        addButton();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_APP_OPENED.equals(intent.getAction()) && bars != null) {
            onAppOpened(intent.getStringExtra(EXTRA_PACKAGE));
        } else if (intent != null && ACTION_CLOSE_APP.equals(intent.getAction())) {
            closeApp(intent.getStringExtra(EXTRA_PACKAGE));
        }
        return START_STICKY;
    }

    private void closeApp(final String packageName) {
        if (packageName == null) {
            return;
        }
        final ActivityManager am = getSystemService(ActivityManager.class);
        for (long delay : CLOSE_RETRY_MS) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    am.killBackgroundProcesses(packageName);
                }
            }, delay);
        }
    }

    /** Hides the bars only with usage access, which is what brings them back when the app leaves the front. */
    private void onAppOpened(String packageName) {
        if (packageName == null || !hasUsageAccess()) {
            return;
        }
        if (bars.hide()) {
            fullscreenApp = packageName;
            lastQuery = System.currentTimeMillis();
            handler.removeCallbacks(poll);
            handler.postDelayed(poll, POLL_MS);
        }
    }

    private void checkForeground() {
        String top = latestResumedPackage();
        if (top == null || top.equals(fullscreenApp)) {
            return;
        }
        if (isSideloaded(top)) {
            fullscreenApp = top;
        } else {
            restoreBars();
        }
    }

    private String latestResumedPackage() {
        long now = System.currentTimeMillis();
        UsageEvents events = usage.queryEvents(lastQuery - POLL_MS, now);
        lastQuery = now;
        UsageEvents.Event event = new UsageEvents.Event();
        String top = null;
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                top = event.getPackageName();
            }
        }
        return top;
    }

    private boolean isSideloaded(String packageName) {
        try {
            return (getPackageManager().getApplicationInfo(packageName, 0).flags & ApplicationInfo.FLAG_SYSTEM) == 0;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private boolean hasUsageAccess() {
        AppOpsManager appOps = getSystemService(AppOpsManager.class);
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    private void restoreBars() {
        handler.removeCallbacks(poll);
        fullscreenApp = null;
        bars.show();
    }

    private void addButton() {
        button = new ImageView(this);
        button.setImageResource(R.drawable.ic_touch);
        button.setPadding(SIZE / 5, SIZE / 5, SIZE / 5, SIZE / 5);
        button.setContentDescription(getString(R.string.menu));
        button.setBackground(roundBackground());
        button.setAlpha(IDLE_ALPHA);

        // A service's own metrics leave out the left bar's width, but overlay coordinates start at the screen edge.
        DisplayMetrics screen = new DisplayMetrics();
        windowManager.getDefaultDisplay().getRealMetrics(screen);
        minX = getResources().getDimensionPixelSize(R.dimen.left_bar);
        rightEdge = screen.widthPixels - getResources().getDimensionPixelSize(R.dimen.right_bar);
        screenHeight = screen.heightPixels;
        maxX = rightEdge - SIZE;
        maxY = screenHeight - SIZE;
        params = new WindowManager.LayoutParams(SIZE, SIZE, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = clamp(prefs.getInt("menu_x", maxX), minX, maxX);
        params.y = clamp(prefs.getInt("menu_y", maxY / 2), 0, maxY);
        button.setOnTouchListener(new DragOrTap());
        windowManager.addView(button, params);
    }

    /** Matches the round buttons on the Chery left bar. */
    private GradientDrawable roundBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(0xE61E2530);
        background.setStroke(2, 0x66FFFFFF);
        return background;
    }

    /** Opens over the button and closes on the next touch anywhere else. */
    private void openMenu() {
        if (menu != null) {
            return;
        }
        menu = LayoutInflater.from(this).inflate(R.layout.overlay_menu, null);
        fillRecents();
        menu.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int width = menu.getMeasuredWidth();
        int height = menu.getMeasuredHeight();
        menuParams = new WindowManager.LayoutParams(width, height, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT);
        menuParams.gravity = Gravity.TOP | Gravity.START;
        int centerX = params.x + SIZE / 2;
        int centerY = params.y + SIZE / 2;
        menuCenterX = centerX;
        menuParams.x = clamp(centerX - width / 2, minX, rightEdge - width);
        menuParams.y = clamp(centerY - height / 2, 0, screenHeight - height);

        menu.findViewById(R.id.menu_home).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                goHome();
            }
        });
        menu.findViewById(R.id.menu_apps).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                restoreBars();
                openApps();
            }
        });
        menu.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_OUTSIDE) {
                    closeMenu();
                    return true;
                }
                return false;
            }
        });

        // Grows out of the button, so it is clear where the menu came from.
        menu.setPivotX(centerX - menuParams.x);
        menu.setPivotY(centerY - menuParams.y);
        menu.setScaleX(0.3f);
        menu.setScaleY(0.3f);
        menu.setAlpha(0f);
        windowManager.addView(menu, menuParams);
        menu.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(160).start();
        handler.postDelayed(autoClose, MENU_TIMEOUT_MS);
    }

    private void fillRecents() {
        if (!hasUsageAccess()) {
            return;
        }
        Recents recents = Recents.load(this, prefs, MAX_RECENTS);
        LinearLayout row = menu.findViewById(R.id.recents);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (final Recents.Entry entry : recents.entries) {
            final View cell = inflater.inflate(R.layout.item_recent, row, false);
            ((ImageView) cell.findViewById(R.id.icon)).setImageDrawable(tileFor(entry));
            ((TextView) cell.findViewById(R.id.label)).setText(entry.label);
            View tile = cell.findViewById(R.id.tile);
            tile.setContentDescription(entry.label);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeMenu();
                    openRecent(entry);
                }
            });
            // Closing a Chery app could stop music or navigation, so only the owner's own apps get the badge.
            if (entry.sideloaded) {
                final boolean inFront = entry.packageName.equals(recents.front);
                View close = cell.findViewById(R.id.close);
                close.setVisibility(View.VISIBLE);
                close.setContentDescription(getString(R.string.close_app, entry.label));
                close.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        v.setEnabled(false);
                        closeFromTray(cell, entry, inFront);
                    }
                });
            }
            row.addView(cell);
        }
        showRecentsRow(row.getChildCount() > 0);
    }

    private void showRecentsRow(boolean show) {
        menu.findViewById(R.id.recents).setVisibility(show ? View.VISIBLE : View.GONE);
        menu.findViewById(R.id.recents_divider).setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private Drawable tileFor(Recents.Entry entry) {
        Drawable tile = tiles.get(entry.cacheKey);
        if (tile == null) {
            tile = Tiles.tile(getResources(), entry.activity.loadIcon(getPackageManager()));
            tiles.put(entry.cacheKey, tile);
        }
        return tile;
    }

    private void openRecent(Recents.Entry entry) {
        try {
            if (!entry.sideloaded) {
                restoreBars();
            }
            startActivity(entry.launch);
            if (entry.sideloaded) {
                onAppOpened(entry.packageName);
            }
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show();
        }
    }

    /** An app in front cannot be killed, so the launcher comes up first and the menu stays open over it. */
    private void closeFromTray(final View cell, Recents.Entry entry, boolean inFront) {
        handler.removeCallbacks(autoClose);
        handler.postDelayed(autoClose, MENU_TIMEOUT_MS);
        prefs.edit().putLong(Recents.CLOSED_AT + entry.packageName, System.currentTimeMillis()).apply();
        if (inFront) {
            goHome();
        }
        closeApp(entry.packageName);
        cell.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(150).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (menu == null) {
                    return;
                }
                LinearLayout row = menu.findViewById(R.id.recents);
                row.removeView(cell);
                showRecentsRow(row.getChildCount() > 0);
                resizeMenu();
            }
        }).start();
    }

    /** Keeps the menu centred on the button as it narrows. */
    private void resizeMenu() {
        menu.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        menuParams.width = menu.getMeasuredWidth();
        menuParams.height = menu.getMeasuredHeight();
        menuParams.x = clamp(menuCenterX - menuParams.width / 2, minX, rightEdge - menuParams.width);
        windowManager.updateViewLayout(menu, menuParams);
    }

    private void closeMenu() {
        handler.removeCallbacks(autoClose);
        if (menu != null && menu.isAttachedToWindow()) {
            windowManager.removeView(menu);
        }
        menu = null;
    }

    private void goHome() {
        handler.removeCallbacks(poll);
        fullscreenApp = null;
        bars.showAll();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
    }

    private final class DragOrTap implements View.OnTouchListener {
        private float downX, downY;
        private int startX, startY;
        private boolean dragging;

        @Override
        public boolean onTouch(View view, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getRawX();
                    downY = event.getRawY();
                    startX = params.x;
                    startY = params.y;
                    dragging = false;
                    view.setAlpha(1f);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - downX;
                    float dy = event.getRawY() - downY;
                    if (!dragging && Math.hypot(dx, dy) > TAP_SLOP) {
                        dragging = true;
                    }
                    if (dragging) {
                        params.x = clamp(startX + (int) dx, minX, maxX);
                        params.y = clamp(startY + (int) dy, 0, maxY);
                        windowManager.updateViewLayout(view, params);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    view.setAlpha(IDLE_ALPHA);
                    if (dragging) {
                        prefs.edit().putInt("menu_x", params.x).putInt("menu_y", params.y).apply();
                    } else {
                        openMenu();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    view.setAlpha(IDLE_ALPHA);
                    return true;
                default:
                    return false;
            }
        }
    }

    /** Keeps the button off the Chery side bars, which are drawn above overlay windows. */
    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private void openApps() {
        Intent intent = new Intent(this, AppsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(poll);
        closeMenu();
        if (bars != null) {
            bars.disconnect();
        }
        if (button != null && button.isAttachedToWindow()) {
            windowManager.removeView(button);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
