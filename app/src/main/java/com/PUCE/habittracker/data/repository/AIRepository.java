package com.PUCE.habittracker.data.repository;

import android.util.Log;

import com.PUCE.habittracker.BuildConfig;
import com.PUCE.habittracker.data.model.AIRecommendation;
import com.PUCE.habittracker.data.model.AIRequestType;
import com.PUCE.habittracker.data.model.CrisisContext;
import com.PUCE.habittracker.data.remote.GeminiApiService;
import com.PUCE.habittracker.data.remote.GeminiRequest;
import com.PUCE.habittracker.data.remote.GeminiResponse;
import com.PUCE.habittracker.data.remote.PromptBuilder;
import com.PUCE.habittracker.data.remote.RetrofitClient;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Repositorio que orquesta las llamadas a la API de Gemini.
 * Usa callbacks para comunicar el resultado al ViewModel
 * (sin corrutinas porque el proyecto es Java puro).
 */
public class AIRepository {

    private static final String TAG = "AIRepository";
    private static AIRepository instance;

    private final GeminiApiService apiService;
    private final Gson gson;

    // ── Interfaz callback para resultados ─────────────────────────

    public interface AICallback<T> {
        void onSuccess(T result);
        void onError(String errorMessage);
    }

    // ── Singleton ─────────────────────────────────────────────────

    private AIRepository() {
        apiService = RetrofitClient.getInstance().getApiService();
        gson       = new Gson();
    }

    public static synchronized AIRepository getInstance() {
        if (instance == null) {
            instance = new AIRepository();
        }
        return instance;
    }

    // ── Métodos públicos ──────────────────────────────────────────

    /**
     * Solicita una recomendación (Crisis, Distracción o Motivación Familiar).
     * El resultado llega al callback en el hilo principal gracias a Retrofit.
     */
    public void getRecommendation(CrisisContext context, AICallback<AIRecommendation> callback) {
        String prompt = buildPromptForContext(context);
        if (prompt == null) {
            callback.onError("Tipo de solicitud no soportado en getRecommendation()");
            return;
        }

        GeminiRequest request = buildRequest(prompt, 0.85f);

        apiService.generateContent(BuildConfig.GEMINI_API_KEY, request)
                .enqueue(new Callback<GeminiResponse>() {
                    @Override
                    public void onResponse(Call<GeminiResponse> call,
                                           Response<GeminiResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            String rawText = response.body().extractText();
                            if (rawText == null) {
                                callback.onError("La IA devolvió una respuesta vacía.");
                                return;
                            }
                            AIRecommendation recommendation =
                                    parseAIResponse(rawText, context.getRequestType());
                            callback.onSuccess(recommendation);
                        } else {
                            callback.onError("Error de API: " + response.code()
                                    + " " + response.message());
                        }
                    }

                    @Override
                    public void onFailure(Call<GeminiResponse> call, Throwable t) {
                        Log.e(TAG, "Error de red", t);
                        callback.onError("Sin conexión. Revisa tu internet e inténtalo de nuevo.");
                    }
                });
    }

    /**
     * Respuesta de chat emocional libre (texto conversacional, no JSON).
     */
    public void getEmotionalChatResponse(
            CrisisContext context,
            String userMessage,
            String chatHistory,
            AICallback<String> callback
    ) {
        String prompt  = PromptBuilder.buildChatPrompt(context, userMessage, chatHistory);
        GeminiRequest request = buildRequest(prompt, 0.9f);

        apiService.generateContent(BuildConfig.GEMINI_API_KEY, request)
                .enqueue(new Callback<GeminiResponse>() {
                    @Override
                    public void onResponse(Call<GeminiResponse> call,
                                           Response<GeminiResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            String text = response.body().extractText();
                            if (text == null) {
                                callback.onError("Respuesta vacía de la IA.");
                            } else {
                                callback.onSuccess(text);
                            }
                        } else {
                            callback.onError("Error " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<GeminiResponse> call, Throwable t) {
                        callback.onError("Sin conexión a internet.");
                    }
                });
    }

    // ── Métodos privados ──────────────────────────────────────────

    private String buildPromptForContext(CrisisContext ctx) {
        switch (ctx.getRequestType()) {
            case CRISIS:            return PromptBuilder.buildCrisisPrompt(ctx);
            case DISTRACTION:       return PromptBuilder.buildDistractionPrompt(ctx);
            case FAMILY_MOTIVATION: return PromptBuilder.buildFamilyMotivationPrompt(ctx);
            default:                return null;
        }
    }

    private GeminiRequest buildRequest(String prompt, float temperature) {
        GeminiRequest.Part part       = new GeminiRequest.Part(prompt);
        GeminiRequest.Content content = new GeminiRequest.Content(
                "user",
                Collections.singletonList(part)
        );
        GeminiRequest.GenerationConfig config =
                new GeminiRequest.GenerationConfig(temperature, 512);

        return new GeminiRequest(Collections.singletonList(content), config);
    }

    /**
     * Parsea el JSON que devuelve Gemini a un AIRecommendation.
     * Si el JSON viene con backticks o texto extra, los limpia primero.
     * Si el parse falla, usa el texto crudo como fallback.
     */
    private AIRecommendation parseAIResponse(String rawText, AIRequestType type) {
        // Limpiar posibles prefijos de markdown que Gemini agrega a veces
        String cleaned = rawText
                .replace("```json", "")
                .replace("```", "")
                .trim();

        try {
            Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> parsed = gson.fromJson(cleaned, mapType);

            return new AIRecommendation(
                    getStringOrDefault(parsed, "supportMessage", rawText),
                    getStringOrDefault(parsed, "quickAction",
                            "Sal a caminar 10 minutos y respira aire fresco."),
                    getStringOrNull(parsed, "breathingExercise"),
                    getStringOrNull(parsed, "motivationalQuote"),
                    type
            );
        } catch (Exception e) {
            Log.w(TAG, "No se pudo parsear JSON de Gemini, usando fallback.", e);
            // Fallback: mostrar el texto crudo como mensaje de apoyo
            return new AIRecommendation(
                    rawText,
                    "Sal a caminar 10 minutos.",
                    "Inhala 4s → aguanta 4s → exhala 4s → pausa 4s",
                    null,
                    type
            );
        }
    }

    private String getStringOrDefault(Map<String, Object> map, String key, String defaultVal) {
        Object val = map.get(key);
        return (val != null) ? val.toString() : defaultVal;
    }

    private String getStringOrNull(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return (val != null && !val.toString().equals("null")) ? val.toString() : null;
    }
}