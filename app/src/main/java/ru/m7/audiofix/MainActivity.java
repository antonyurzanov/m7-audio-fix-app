package ru.m7.audiofix;

import android.app.Activity;
import android.os.Bundle;

/**
 * Minimal launcher: marks the package as used and runs the command once.
 * The actual automation is in CommandService and does not use the UI.
 */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CommandService.start(this);
        finish();
    }
}
