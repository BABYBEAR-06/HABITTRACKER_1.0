// data/model/CrisisContext.java
package com.PUCE.habittracker.data.model;

/**
 * Contexto del usuario para todos los prompts de Gemini.
 *
 * CORRECCIONES en esta versión:
 *   1. Campo requestType + getter getRequestType()
 *      → soluciona el error en AIRepository.java
 *
 *   2. Método withRequestType(AIRequestType)
 *      → soluciona los errores en CrisisViewModel.java
 *      → devuelve una NUEVA instancia con el tipo cambiado,
 *        dejando el original inmutable (patrón "copy-with")
 */
public class CrisisContext {

    private final String        userName;
    private final HabitType     habitType;
    private final int           streakDays;
    private final MoodType      currentMood;
    private final String        familyMotivation;
    private final AIRequestType requestType;

    private CrisisContext(Builder b) {
        this.userName         = b.userName;
        this.habitType        = b.habitType;
        this.streakDays       = b.streakDays;
        this.currentMood      = b.currentMood;
        this.familyMotivation = b.familyMotivation;
        this.requestType      = b.requestType;
    }

    // ── Getters ───────────────────────────────────────────────────

    public String        getUserName()         { return userName;         }
    public HabitType     getHabitType()        { return habitType;        }
    public int           getStreakDays()       { return streakDays;       }
    public MoodType      getCurrentMood()      { return currentMood;      }
    public String        getFamilyMotivation() { return familyMotivation; }
    public AIRequestType getRequestType()      { return requestType;      }

    // ── withRequestType() ─────────────────────────────────────────
    /**
     * Devuelve una copia de este contexto con el requestType cambiado.
     *
     * Usado en CrisisViewModel para reutilizar el mismo contexto base
     * y solo cambiar el tipo de solicitud según el botón pulsado:
     *
     *   context.withRequestType(AIRequestType.CRISIS)
     *   context.withRequestType(AIRequestType.DISTRACTION)
     *   context.withRequestType(AIRequestType.FAMILY_MOTIVATION)
     *
     * No modifica el objeto original (inmutabilidad garantizada).
     */
    public CrisisContext withRequestType(AIRequestType type) {
        return new Builder()
                .userName(this.userName)
                .habitType(this.habitType)
                .streakDays(this.streakDays)
                .currentMood(this.currentMood)
                .familyMotivation(this.familyMotivation)
                .requestType(type)
                .build();
    }

    // ── Builder ───────────────────────────────────────────────────

    public static class Builder {
        private String        userName         = "Usuario";
        private HabitType     habitType        = HabitType.ALCOHOL;
        private int           streakDays       = 0;
        private MoodType      currentMood      = MoodType.CALM;
        private String        familyMotivation = "";
        private AIRequestType requestType      = AIRequestType.CRISIS;

        public Builder userName(String v)           { userName = v;         return this; }
        public Builder habitType(HabitType v)       { habitType = v;        return this; }
        public Builder streakDays(int v)            { streakDays = v;       return this; }
        public Builder currentMood(MoodType v)      { currentMood = v;      return this; }
        public Builder familyMotivation(String v)   { familyMotivation = v; return this; }
        public Builder requestType(AIRequestType v) { requestType = v;      return this; }

        public CrisisContext build() { return new CrisisContext(this); }
    }

    // ── Enums de dominio ──────────────────────────────────────────

    public enum HabitType {
        ALCOHOL("consumo de alcohol"),
        TOBACCO("consumo de tabaco/vape"),
        DIGITAL("uso excesivo de redes sociales y pantallas"),
        FOOD("alimentación compulsiva por ansiedad");

        private final String displayName;
        HabitType(String d) { this.displayName = d; }
        public String getDisplayName() { return displayName; }
    }

    public enum MoodType {
        CALM("tranquilo y en calma"),
        HAPPY("feliz y positivo"),
        STRONG("fuerte y motivado"),
        ANXIOUS("ansioso y con tensión"),
        TIRED("cansado y con poca energía");

        private final String label;
        MoodType(String l) { this.label = l; }
        public String getLabel() { return label; }
    }
}