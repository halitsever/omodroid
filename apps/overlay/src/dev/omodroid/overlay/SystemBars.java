package dev.omodroid.overlay;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.util.Log;

/** Client for the Chery SystemUI service that shows and hides the side bars (com.chery.window.IWindowUiVisibility). */
final class SystemBars implements ServiceConnection {
    private static final String TAG = "omodroid";
    private static final String DESCRIPTOR = "com.chery.window.IWindowUiVisibility";
    private static final int TRANSACTION_SET_UI_VISIBILITY = 2;
    private static final int LEFT_BAR = 1;
    private static final int RIGHT_BAR = 2;
    private static final int HIDE = 0;
    private static final int SHOW = 2;
    private static final String KEY_HIDDEN = "bars_hidden";

    private final Context context;
    private final SharedPreferences prefs;
    private IBinder binder;
    private boolean bound;

    SystemBars(Context context, SharedPreferences prefs) {
        this.context = context;
        this.prefs = prefs;
    }

    void connect() {
        Intent intent = new Intent("com.android.systemui.action.uivisibility")
                .setComponent(new ComponentName("com.android.systemui", "com.android.systemui.SystemUIService"));
        bound = context.bindService(intent, this, Context.BIND_AUTO_CREATE);
        if (!bound) {
            Log.w(TAG, "SystemUI visibility service not found");
        }
    }

    void disconnect() {
        show();
        if (bound) {
            context.unbindService(this);
            bound = false;
        }
        binder = null;
    }

    boolean isHidden() {
        return prefs.getBoolean(KEY_HIDDEN, false);
    }

    boolean hide() {
        boolean left = set(LEFT_BAR, HIDE);
        boolean right = set(RIGHT_BAR, HIDE);
        if (left || right) {
            prefs.edit().putBoolean(KEY_HIDDEN, true).apply();
        }
        return left || right;
    }

    /** Shows only bars this app hid, so a fullscreen CarPlay or camera view keeps its own state. */
    void show() {
        if (!isHidden()) {
            return;
        }
        set(LEFT_BAR, SHOW);
        set(RIGHT_BAR, SHOW);
        prefs.edit().putBoolean(KEY_HIDDEN, false).apply();
    }

    /** For going home, where the launcher expects both bars whoever hid them. */
    void showAll() {
        set(LEFT_BAR, SHOW);
        set(RIGHT_BAR, SHOW);
        prefs.edit().putBoolean(KEY_HIDDEN, false).apply();
    }

    private boolean set(int bar, int visibility) {
        IBinder remote = binder;
        if (remote == null) {
            return false;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeInt(bar);
            data.writeInt(visibility);
            data.writeString(TAG);
            data.writeString(context.getPackageName());
            remote.transact(TRANSACTION_SET_UI_VISIBILITY, data, reply, 0);
            reply.readException();
            return true;
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "setUiVisibility failed", e);
            return false;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        binder = service;
        // Bars left hidden by a killed earlier run come back here.
        show();
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        binder = null;
    }
}
