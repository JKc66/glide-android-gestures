package com.local.gesturerestorer;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;

import com.local.gesturerestorer.core.GestureHelper;

public class QuickApplyActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        GestureHelper.ApplyResult res = GestureHelper.applyIfNeeded(this, "shortcut");
        GestureHelper.syncPeriodicJob(this);
        Toast.makeText(getApplicationContext(), "Glide restored", Toast.LENGTH_SHORT).show();
        finish();
    }
}
