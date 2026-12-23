package ru.m7.audiofix;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class RunNowReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!"ru.m7.audiofix.RUN_NOW".equals(intent.getAction())) {
            return;
        }
        Log.i("M7AudioCmd", "run_now broadcast");
        CommandService.start(context);
    }
}
