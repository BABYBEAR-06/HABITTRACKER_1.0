package com.PUCE.habittracker.data.model;

/**
 * Tipos de hábitos destructivos que la app monitorea.
 * Cada valor tiene un nombre legible para mostrar en UI.
 */
public enum HabitType {
    ALCOHOL("Alcohol"),
    SMOKING("Tabaco / Vape"),
    SCREEN_TIME("Tiempo en pantalla"),
    SOCIAL_MEDIA("Redes sociales"),
    COMPULSIVE_SHOPPING("Compras compulsivas");

    private final String displayName;

    HabitType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}