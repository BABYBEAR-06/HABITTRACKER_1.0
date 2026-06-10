// data/remote/PromptBuilder.java
package com.PUCE.habittracker.data.remote;

import com.PUCE.habittracker.data.model.CrisisContext;

/**
 * Centraliza la construcción de todos los prompts para Gemini.
 * Ajustar el tono o el formato JSON aquí no requiere tocar ningún Repository.
 *
 * PROMPTS DISPONIBLES:
 *   buildDashboardPrompt()    → motivacional del hero + frase del día (JSON)
 *   buildCrisisPrompt()       → apoyo emocional de crisis (JSON)
 *   buildFamilyMotivationPrompt() → motivación familiar (JSON)
 *   buildDistractionPrompt()  → actividad de distracción (JSON)
 *   buildChatPrompt()         → chat libre conversacional (texto plano)
 */
public class PromptBuilder {

    private PromptBuilder() { /* Clase utilitaria, no instanciar */ }

    // ─────────────────────────────────────────────────────────────────────────
    // NUEVO: Prompt para el Dashboard
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Genera los dos textos de IA que aparecen en el dashboard:
     *   1. motivational_message → dentro del hero card (debajo del círculo de racha)
     *   2. daily_quote          → al fondo del dashboard
     *
     * El prompt incluye el contexto real del usuario para que Gemini
     * personalice ambos textos, NO devuelva frases genéricas.
     *
     * Formato de respuesta requerido (JSON estricto, sin markdown):
     * {
     *   "motivational_message": "...",
     *   "daily_quote": "..."
     * }
     *
     * @param ctx Contexto actual del usuario (hábito + racha + mood)
     * @return Prompt listo para enviar a Gemini
     */
    public static String buildDashboardPrompt(CrisisContext ctx) {
        String streakContext = buildStreakContext(ctx.getStreakDays());

        return "Eres un terapeuta cognitivo-conductual especializado en recuperación de adicciones.\n" +
                "Tu comunicación es cálida, empática, directa y nunca condescendiente.\n" +
                "Hablas en español de Latinoamérica, tuteo informal.\n\n" +
                "CONTEXTO DEL USUARIO HOY:\n" +
                "- Nombre: " + ctx.getUserName() + "\n" +
                "- Hábito que está trabajando: " + ctx.getHabitType().getDisplayName() + "\n" +
                "- Racha actual: " + ctx.getStreakDays() + " días\n" +
                "- Estado de ánimo: " + ctx.getCurrentMood().getLabel() + "\n" +
                "- Contexto de la racha: " + streakContext + "\n\n" +
                "TAREA — genera exactamente 2 textos personalizados:\n\n" +
                "1. motivational_message: Un mensaje motivacional de 1-2 oraciones (máx. 18 palabras).\n" +
                "   Aparece debajo del número de días en el dashboard. Debe ser específico a " +
                ctx.getStreakDays() + " días y al mood '" + ctx.getCurrentMood().getLabel() + "'.\n" +
                "   NO uses frases como 'cada día cuenta' o 'tú puedes'. Sé concreto y humano.\n\n" +
                "2. daily_quote: Una reflexión del día de 1-2 oraciones (máx. 22 palabras).\n" +
                "   Puede ser una cita de autor real o reflexión original sobre " +
                ctx.getHabitType().getDisplayName() + ".\n" +
                "   Que inspire sin ser cursi.\n\n" +
                "Responde ÚNICAMENTE con este JSON (sin markdown, sin backticks, sin texto extra):\n" +
                "{\n" +
                "  \"motivational_message\": \"texto aquí\",\n" +
                "  \"daily_quote\": \"texto aquí\"\n" +
                "}";
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Prompts existentes (sin cambios)
    // ─────────────────────────────────────────────────────────────────────────

    /** Prompt para el Botón de Crisis — terapeuta cognitivo-conductual. */
    public static String buildCrisisPrompt(CrisisContext ctx) {
        return "Eres un terapeuta cognitivo-conductual empático y cálido.\n" +
                "El usuario se llama " + ctx.getUserName() + " y está pasando por un momento difícil.\n\n" +
                "Contexto:\n" +
                "- Hábito que está reduciendo: " + ctx.getHabitType().getDisplayName() + "\n" +
                "- Lleva " + ctx.getStreakDays() + " días de racha sin recaída\n" +
                "- Estado de ánimo actual: " + ctx.getCurrentMood().getLabel() + "\n\n" +
                "Responde ÚNICAMENTE con un JSON válido (sin markdown, sin backticks):\n" +
                "{\n" +
                "  \"supportMessage\": \"Mensaje empático de 2-3 oraciones dirigido a " + ctx.getUserName() + "\",\n" +
                "  \"quickAction\": \"Acción concreta que puede hacer en los próximos 5 minutos\",\n" +
                "  \"breathingExercise\": \"Instrucción de respiración 4-7-8 o box breathing\",\n" +
                "  \"motivationalQuote\": \"Frase corta de aliento personalizada\"\n" +
                "}\n\n" +
                "Tono: cálido, esperanzador, nunca condescendiente. No uses clichés.";
    }

    /** Prompt para motivación familiar — menciona al usuario y su motivación. */
    public static String buildFamilyMotivationPrompt(CrisisContext ctx) {
        return "Eres un coach motivacional que ayuda a personas a recordar por qué luchan.\n\n" +
                "El usuario se llama " + ctx.getUserName() + ".\n" +
                "Su motivación personal: \"" + ctx.getFamilyMotivation() + "\"\n" +
                "Hábito que está controlando: " + ctx.getHabitType().getDisplayName() + "\n" +
                "Días de racha: " + ctx.getStreakDays() + "\n\n" +
                "Responde SOLO con JSON válido (sin markdown):\n" +
                "{\n" +
                "  \"supportMessage\": \"Mensaje que mencione a " + ctx.getUserName() + " y su motivación familiar\",\n" +
                "  \"quickAction\": \"Acción que refuerce el vínculo familiar\",\n" +
                "  \"breathingExercise\": null,\n" +
                "  \"motivationalQuote\": \"Frase corta con el nombre " + ctx.getUserName() + "\"\n" +
                "}\n\n" +
                "Sé específico, emotivo y auténtico.";
    }

    /** Prompt para el botón Distracción — más ligero, orientado a actividades. */
    public static String buildDistractionPrompt(CrisisContext ctx) {
        return "Eres un amigo positivo y creativo.\n" +
                "El usuario " + ctx.getUserName() + " quiere distraerse de su antojo de " +
                ctx.getHabitType().getDisplayName() + ".\n" +
                "Lleva " + ctx.getStreakDays() + " días de racha. Estado de ánimo: " +
                ctx.getCurrentMood().getLabel() + ".\n\n" +
                "Responde SOLO con JSON válido (sin markdown):\n" +
                "{\n" +
                "  \"supportMessage\": \"Reconocimiento breve y animado del logro de " + ctx.getUserName() + "\",\n" +
                "  \"quickAction\": \"Actividad específica de 10-15 minutos: física, creativa o social\",\n" +
                "  \"breathingExercise\": null,\n" +
                "  \"motivationalQuote\": \"Frase energizante y breve\"\n" +
                "}\n";
    }

    /** Prompt para el chat emocional libre (respuesta conversacional, no JSON). */
    public static String buildChatPrompt(CrisisContext ctx, String userMessage, String chatHistory) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres un coach de bienestar empático. Apoyas a ")
                .append(ctx.getUserName())
                .append(" en su proceso de reducir ")
                .append(ctx.getHabitType().getDisplayName())
                .append(".\nRacha actual: ").append(ctx.getStreakDays()).append(" días.\n\n");

        if (chatHistory != null && !chatHistory.isEmpty()) {
            sb.append("Historial reciente:\n").append(chatHistory).append("\n\n");
        }

        sb.append("Mensaje del usuario: \"").append(userMessage).append("\"\n\n")
                .append("Responde de forma natural y conversacional (no JSON).\n")
                .append("Máximo 4 oraciones. Puedes sugerir actividades si es pertinente.\n")
                .append("Tono: como un amigo cercano que apoya sin juzgar.");

        return sb.toString();
    }

    // ─── Helper privado ───────────────────────────────────────────────────────

    /**
     * Texto contextual sobre la etapa de la racha.
     * Enriquece el prompt para que Gemini sepa en qué momento está el usuario.
     */
    private static String buildStreakContext(int days) {
        if (days == 0)            return "acaba de empezar hoy, es su día 1";
        if (days <= 3)            return "está en los primeros días, los más difíciles";
        if (days <= 6)            return "está completando su primera semana";
        if (days == 7)            return "acaba de completar exactamente una semana";
        if (days <= 13)           return "ya pasó la primera semana, tiene momentum";
        if (days <= 20)           return "lleva 2 semanas, los hábitos neurológicos ya cambian";
        if (days <= 29)           return "está cerca del primer mes, momento crítico";
        if (days == 30)           return "acaba de completar su primer mes, gran logro";
        if (days <= 89)           return "tiene más de un mes de racha sólida";
        return "tiene una racha extraordinaria de más de 3 meses";
    }
}