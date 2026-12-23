package ru.m7.audiofix;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        Log.i("M7AudioCmd", "boot_completed user=" + android.os.Process.myUserHandle());
        CommandService.start(context);
    }
}
