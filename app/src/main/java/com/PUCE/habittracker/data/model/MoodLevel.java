package com.PUCE.habittracker.data.model;

/**
 * Niveles de estado de ánimo que el usuario selecciona
 * en el Dashboard antes de pedir ayuda a la IA.
 */
public enum MoodLevel {
    VERY_BAD("😢", "Muy mal"),
    BAD("😕",     "Mal"),
    NEUTRAL("😐", "Regular"),
    GOOD("🙂",    "Bien"),
    VERY_GOOD("😊","Muy bien");

    private final String emoji;
    private final String label;

    MoodLevel(String emoji, String label) {
        this.emoji = emoji;
        this.label = label;
    }

    public String getEmoji()  { return emoji; }
    public String getLabel()  { return label; }
}