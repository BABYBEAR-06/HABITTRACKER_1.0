package com.PUCE.habittracker.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * BlockRulesManager
 *
 * Singleton que centraliza toda la lógica de qué apps están bloqueadas y cuándo.
 * Los datos se persisten en SharedPreferences para sobrevivir reinicios del servicio.
 *
 * ESTRUCTURA DE DATOS:
 *   blockedPackages: Map<String, Long>
 *     - clave  : package name de la app (e.g. "com.instagram.android")
 *     - valor  : timestamp en ms hasta el que está bloqueada (0 = indefinido)
 *
 * PAQUETES PREDEFINIDOS POR ADICCIÓN (usados en el onboarding y en el Dashboard):
 *   REDES_SOCIALES : Instagram, TikTok, Twitter/X, Facebook, Snapchat
 *   COMPRAS        : Amazon, Temu, Shein, Mercado Libre, AliExpress
 *   VIDEOJUEGOS    : Free Fire, PUBG, Clash of Clans, Roblox
 */
public class BlockRulesManager {

    private static BlockRulesManager instance;

    private static final String PREFS_NAME  = "block_rules_prefs";
    private static final String KEY_RULES   = "block_rules_json";
    // Clave para guardar desbloqueos temporales (5 min de gracia)
    private static final String KEY_TEMP    = "temp_unblock_json";

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    // Reglas activas: package → timestamp de expiración (0 = indefinido)
    private Map<String, Long> blockedPackages;
    // Desbloqueos temporales: package → timestamp de expiración del permiso de 5 min
    private Map<String, Long> tempUnblocks;

    // ── Paquetes predefinidos por categoría ──────────────────────────────────

    public static final List<String> PACKAGES_REDES_SOCIALES = Arrays.asList(
            "com.instagram.android",
            "com.zhiliaoapp.musically",   // TikTok
            "com.twitter.android",
            "com.facebook.katana",
            "com.snapchat.android",
            "com.pinterest"
    );

    public static final List<String> PACKAGES_COMPRAS = Arrays.asList(
            "com.amazon.mShop.android.shopping",
            "com.einnovation.temu",
            "com.zzkko",                   // Shein
            "com.mercadolibre",
            "com.alibaba.aliexpresshd",
            "com.ebay.mobile"
    );

    public static final List<String> PACKAGES_VIDEOJUEGOS = Arrays.asList(
            "com.dts.freefireth",          // Free Fire
            "com.tencent.ig",              // PUBG
            "com.supercell.clashofclans",
            "com.roblox.client",
            "com.mojang.minecraftpe"
    );

    // ─────────────────────────────────────────────────────────────────────────

    private BlockRulesManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        loadFromPrefs();
    }

    public static synchronized BlockRulesManager getInstance(Context context) {
        if (instance == null) {
            instance = new BlockRulesManager(context);
        }
        return instance;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // API PÚBLICA
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Verifica si un package está bloqueado en este momento.
     * Tiene en cuenta desbloqueos temporales (botón "5 minutos de gracia").
     *
     * @param packageName Package a verificar
     * @return true si debe mostrarse la pantalla de bloqueo
     */
    public boolean isBlocked(String packageName) {
        // ¿Tiene un desbloqueo temporal vigente?
        if (hasTempUnblock(packageName)) return false;

        if (!blockedPackages.containsKey(packageName)) return false;

        long expiresAt = blockedPackages.get(packageName);
        if (expiresAt == 0) return true; // bloqueo indefinido

        // Bloqueo con temporizador: verificar si aún está activo
        if (System.currentTimeMillis() > expiresAt) {
            // Expiró: limpiar regla
            blockedPackages.remove(packageName);
            saveToPrefs();
            return false;
        }
        return true;
    }

    /**
     * Bloquea un package por una cantidad de horas.
     *
     * @param packageName Package a bloquear (e.g. "com.instagram.android")
     * @param hours       Horas de bloqueo. 0 = indefinido.
     */
    public void blockApp(String packageName, int hours) {
        long expiresAt = hours == 0 ? 0
                : System.currentTimeMillis() + (hours * 60L * 60L * 1000L);
        blockedPackages.put(packageName, expiresAt);
        saveToPrefs();
    }

    /**
     * Bloquea todos los packages de una categoría de adicción.
     *
     * @param category "redes", "compras" o "juegos"
     * @param hours    Horas de bloqueo (0 = indefinido)
     */
    public void blockCategory(String category, int hours) {
        List<String> packages = getPackagesForCategory(category);
        for (String pkg : packages) {
            blockApp(pkg, hours);
        }
    }

    /**
     * Concede un desbloqueo temporal de 5 minutos para que el usuario
     * pueda usar la app brevemente. Registra la "recaída" en Firestore
     * (esto lo llama BlockerActivity).
     *
     * @param packageName Package a desbloquear temporalmente
     */
    public void grantTemporaryUnblock(String packageName) {
        long expiresAt = System.currentTimeMillis() + (5L * 60L * 1000L); // 5 minutos
        tempUnblocks.put(packageName, expiresAt);
        saveTempUnblocks();
    }

    /**
     * Elimina el bloqueo de un package completamente.
     */
    public void unblockApp(String packageName) {
        blockedPackages.remove(packageName);
        saveToPrefs();
    }

    /**
     * Retorna todos los packages actualmente bloqueados.
     */
    public Map<String, Long> getBlockedPackages() {
        return new HashMap<>(blockedPackages);
    }

    /**
     * Calcula el tiempo restante de bloqueo en minutos.
     * @return -1 si el bloqueo es indefinido, 0 si expiró, N minutos si tiene tiempo.
     */
    public long getRemainingMinutes(String packageName) {
        if (!blockedPackages.containsKey(packageName)) return 0;
        long expiresAt = blockedPackages.get(packageName);
        if (expiresAt == 0) return -1; // indefinido
        long remaining = (expiresAt - System.currentTimeMillis()) / 60000;
        return Math.max(0, remaining);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS PRIVADOS
    // ─────────────────────────────────────────────────────────────────────────

    private boolean hasTempUnblock(String packageName) {
        if (!tempUnblocks.containsKey(packageName)) return false;
        long expiresAt = tempUnblocks.get(packageName);
        if (System.currentTimeMillis() > expiresAt) {
            tempUnblocks.remove(packageName);
            saveTempUnblocks();
            return false;
        }
        return true;
    }

    private List<String> getPackagesForCategory(String category) {
        switch (category) {
            case "redes":   return PACKAGES_REDES_SOCIALES;
            case "compras": return PACKAGES_COMPRAS;
            case "juegos":  return PACKAGES_VIDEOJUEGOS;
            default:        return Arrays.asList();
        }
    }

    @SuppressWarnings("unchecked")
    private void loadFromPrefs() {
        Type type = new TypeToken<Map<String, Long>>(){}.getType();

        String rulesJson = prefs.getString(KEY_RULES, null);
        blockedPackages = rulesJson != null
                ? gson.fromJson(rulesJson, type)
                : new HashMap<>();

        String tempJson = prefs.getString(KEY_TEMP, null);
        tempUnblocks = tempJson != null
                ? gson.fromJson(tempJson, type)
                : new HashMap<>();
    }

    private void saveToPrefs() {
        prefs.edit().putString(KEY_RULES, gson.toJson(blockedPackages)).apply();
    }

    private void saveTempUnblocks() {
        prefs.edit().putString(KEY_TEMP, gson.toJson(tempUnblocks)).apply();
    }
}