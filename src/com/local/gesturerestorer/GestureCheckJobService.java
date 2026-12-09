package com.local.gesturerestorer;

import android.app.job.JobParameters;
import android.app.job.JobService;

import com.local.gesturerestorer.core.GestureHelper;
import com.local.gesturerestorer.core.GesturePrefs;

public class GestureCheckJobService extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        if (!GesturePrefs.isUserEnabled(this)) {
            return false;
        }
        String source = (params != null && params.getJobId() == GestureHelper.JOB_ID_BOOT_DELAYED)
                ? "boot+15s"
                : "periodic";
        GestureHelper.applyIfNeeded(this, source);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
