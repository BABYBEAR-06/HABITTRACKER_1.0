// data/model/AIRequestType.java
package com.PUCE.habittracker.data.model;

/**
 * Tipo de solicitud que se envía a Gemini.
 * Cada tipo genera un prompt distinto y se renderiza diferente en UI.
 */
public enum AIRequestType {
    CRISIS,             // Botón de Crisis — contención emocional + respiración
    DISTRACTION,        // Botón Distracción — actividades rápidas y ligeras
    FAMILY_MOTIVATION,  // Mensajes motivacionales con contexto familiar
    EMOTIONAL_CHAT      // Chat libre de apoyo emocional
}