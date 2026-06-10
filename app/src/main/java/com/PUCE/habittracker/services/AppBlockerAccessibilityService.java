package com.PUCE.habittracker.services;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

import com.PUCE.habittracker.ui.blocker.BlockerActivity;
import com.PUCE.habittracker.utils.BlockRulesManager;

/**
 * AppBlockerAccessibilityService
 * Detecta qué app pasa a primer plano y lanza BlockerActivity si está bloqueada.
 */
public class AppBlockerAccessibilityService extends AccessibilityService {

    private static final String OUR_PACKAGE  = "com.PUCE.habittracker";
    private static final String LAUNCHER_PKG = "com.android.launcher3";
    private String lastDetectedPackage = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;

        CharSequence packageNameCS = event.getPackageName();
        if (packageNameCS == null) return;

        String packageName = packageNameCS.toString();
        if (packageName.equals(OUR_PACKAGE))  return;
        if (packageName.equals(LAUNCHER_PKG)) return;
        if (packageName.equals(lastDetectedPackage)) return;

        lastDetectedPackage = packageName;

        if (BlockRulesManager.getInstance(this).isBlocked(packageName)) {
            Intent intent = new Intent(this, BlockerActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            intent.putExtra(BlockerActivity.EXTRA_BLOCKED_PACKAGE, packageName);
            startActivity(intent);
        }
    }

    @Override public void onInterrupt() {}

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes          = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        info.feedbackType        = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.notificationTimeout = 100;
        info.flags               = AccessibilityServiceInfo.DEFAULT;
        setServiceInfo(info);
    }
}