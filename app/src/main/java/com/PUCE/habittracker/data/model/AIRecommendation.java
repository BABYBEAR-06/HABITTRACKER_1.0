package com.PUCE.habittracker.data.model;

/**
 * Objeto parseado de la respuesta JSON de Gemini.
 * El ViewModel expone este modelo a la UI para renderizar
 * el mensaje de apoyo, la acción y el ejercicio de respiración.
 */
public class AIRecommendation {

    private final String supportMessage;      // Mensaje empático principal
    private final String quickAction;         // Acción concreta de distracción
    private final String breathingExercise;   // Ejercicio de respiración (puede ser null)
    private final String motivationalQuote;   // Frase motivacional (puede ser null)
    private final AIRequestType requestType;  // Para que la UI sepa cómo renderizar

    public AIRecommendation(
            String supportMessage,
            String quickAction,
            String breathingExercise,
            String motivationalQuote,
            AIRequestType requestType
    ) {
        this.supportMessage    = supportMessage;
        this.quickAction       = quickAction;
        this.breathingExercise = breathingExercise;
        this.motivationalQuote = motivationalQuote;
        this.requestType       = requestType;
    }

    public String       getSupportMessage()    { return supportMessage; }
    public String       getQuickAction()       { return quickAction; }
    public String       getBreathingExercise() { return breathingExercise; }
    public String       getMotivationalQuote() { return motivationalQuote; }
    public AIRequestType getRequestType()      { return requestType; }
}