// data/model/DashboardAIContent.java
package com.PUCE.habittracker.data.model;

/**
 * Resultado parseado de Gemini para el dashboard.
 *
 * GeminiRepository parsea el JSON de respuesta y construye este objeto.
 * DashboardViewModel lo recibe y actualiza los LiveData correspondientes.
 *
 * Campos:
 *   motivationalMessage → aparece debajo del número de días en el hero card
 *   dailyQuote          → aparece al fondo del dashboard en la quote card
 */
public class DashboardAIContent {

    private final String motivationalMessage;
    private final String dailyQuote;

    public DashboardAIContent(String motivationalMessage, String dailyQuote) {
        this.motivationalMessage = motivationalMessage;
        this.dailyQuote          = dailyQuote;
    }

    public String getMotivationalMessage() { return motivationalMessage; }
    public String getDailyQuote()          { return dailyQuote;          }
}