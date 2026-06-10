package com.PUCE.habittracker.utils;

import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import com.PUCE.habittracker.services.AppBlockerAccessibilityService;

/**
 * PermissionHelper
 * Verifica el estado de los dos permisos de sistema del módulo de bloqueo.
 */
public class PermissionHelper {

    /**
     * Verifica si el permiso PACKAGE_USAGE_STATS fue concedido.
     * Ajustes > Acceso a datos de uso.
     */
    public static boolean hasUsageStatsPermission(Context context) {
        try {
            AppOpsManager appOps =
                    (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            int mode = appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.getPackageName()
            );
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verifica si el AccessibilityService de HabitTracker está activo.
     * Busca el ComponentName en la lista de servicios habilitados.
     */
    public static boolean isAccessibilityServiceEnabled(Context context) {
        ComponentName expectedComponent = new ComponentName(
                context,
                AppBlockerAccessibilityService.class
        );
        String expectedString = expectedComponent.flattenToString();

        String enabledServices = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );

        if (enabledServices == null || enabledServices.isEmpty()) return false;

        TextUtils.SimpleStringSplitter splitter =
                new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);

        while (splitter.hasNext()) {
            if (splitter.next().equalsIgnoreCase(expectedString)) return true;
        }
        return false;
    }
}