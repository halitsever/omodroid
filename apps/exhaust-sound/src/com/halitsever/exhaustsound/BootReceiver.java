package com.halitsever.exhaustsound;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (ExhaustService.isOn(context)) {
            context.startForegroundService(new Intent(context, ExhaustService.class));
        }
    }
}
