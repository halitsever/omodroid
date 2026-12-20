package dev.omodroid.wallpaper;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.util.Log;

/** Hides the Chery left bar while this screen is in front, through SystemUI's exported visibility service. */
final class LeftBar implements ServiceConnection {
    private static final String TAG = "omodroid-wallpaper";
    private static final String DESCRIPTOR = "com.chery.window.IWindowUiVisibility";
    private static final int TRANSACTION_SET_UI_VISIBILITY = 2;
    private static final int LEFT_BAR = 1;
    private static final int HIDE = 0;
    private static final int SHOW = 2;

    private final Context context;
    private IBinder binder;
    private boolean bound;
    private boolean hidden;

    LeftBar(Context context) {
        this.context = context;
    }

    void hide() {
        hidden = true;
        if (binder != null) {
            set(HIDE);
        } else if (!bound) {
            Intent intent = new Intent("com.android.systemui.action.uivisibility")
                    .setComponent(new ComponentName("com.android.systemui", "com.android.systemui.SystemUIService"));
            bound = context.bindService(intent, this, Context.BIND_AUTO_CREATE);
        }
    }

    void release() {
        if (hidden) {
            set(SHOW);
            hidden = false;
        }
        if (bound) {
            context.unbindService(this);
            bound = false;
        }
        binder = null;
    }

    private void set(int visibility) {
        IBinder remote = binder;
        if (remote == null) {
            return;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeInt(LEFT_BAR);
            data.writeInt(visibility);
            data.writeString(TAG);
            data.writeString(context.getPackageName());
            remote.transact(TRANSACTION_SET_UI_VISIBILITY, data, reply, 0);
            reply.readException();
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "setUiVisibility failed", e);
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        binder = service;
        if (hidden) {
            set(HIDE);
        }
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        binder = null;
    }
}
