// data/repository/GeminiRepository.java
package com.PUCE.habittracker.data.repository;

import android.util.Log;

import com.PUCE.habittracker.BuildConfig;
import com.PUCE.habittracker.data.model.CrisisContext;
import com.PUCE.habittracker.data.model.DashboardAIContent;
import com.PUCE.habittracker.data.remote.GeminiApiService;
import com.PUCE.habittracker.data.remote.GeminiRequest;
import com.PUCE.habittracker.data.remote.GeminiResponse;
import com.PUCE.habittracker.data.remote.PromptBuilder;
import com.PUCE.habittracker.data.remote.RetrofitClient;

import org.json.JSONObject;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * GeminiRepository — capa de acceso a la IA de Gemini.
 *
 * RESPONSABILIDADES:
 *   1. Construir el GeminiRequest a partir del prompt.
 *   2. Ejecutar la llamada Retrofit de forma asíncrona (enqueue).
 *   3. Parsear el JSON de respuesta de forma segura.
 *   4. Notificar al ViewModel via callback (patrón Java sin coroutines).
 *   5. Si la IA falla → llamar onError con fallback contextual (nunca null).
 *   6. Caché en memoria: evita llamadas repetidas en la misma sesión.
 *
 * PATRÓN DE USO desde el ViewModel:
 *   repository.getDashboardContent(ctx, new GeminiRepository.DashboardCallback() {
 *       public void onSuccess(DashboardAIContent content) {
 *           motivationalMessage.postValue(content.getMotivationalMessage());
 *           dailyQuote.postValue(content.getDailyQuote());
 *           isAILoading.postValue(false);
 *       }
 *       public void onError(String error, DashboardAIContent fallback) {
 *           motivationalMessage.postValue(fallback.getMotivationalMessage());
 *           dailyQuote.postValue(fallback.getDailyQuote());
 *           isAILoading.postValue(false);
 *       }
 *   });
 */
public class GeminiRepository {

    private static final String TAG = "GeminiRepository";

    // ── Singleton ─────────────────────────────────────────────────────────────
    private static GeminiRepository instance;

    public static synchronized GeminiRepository getInstance() {
        if (instance == null) instance = new GeminiRepository();
        return instance;
    }

    private GeminiRepository() {}

    // ── Caché en memoria (30 minutos) ─────────────────────────────────────────
    private DashboardAIContent cachedDashboard    = null;
    private String             cacheKey           = "";
    private long               cacheTimestampMs   = 0L;
    private static final long  CACHE_TTL_MS       = 30 * 60 * 1000L;

    // ─────────────────────────────────────────────────────────────────────────
    // Interfaces de callback (reemplazan las lambdas/suspend de Kotlin)
    // ─────────────────────────────────────────────────────────────────────────

    /** Callback para el contenido del dashboard (motivacional + frase del día). */
    public interface DashboardCallback {
        void onSuccess(DashboardAIContent content);

        /**
         * Se llama cuando la IA falla por red o error de parseo.
         * @param error    Mensaje técnico del error (para logs)
         * @param fallback Contenido contextual local — NUNCA es null
         */
        void onError(String error, DashboardAIContent fallback);
    }

    /** Callback genérico para respuestas JSON (crisis, distracción, familia). */
    public interface JsonCallback {
        void onSuccess(JSONObject json);
        void onError(String error);
    }

    /** Callback para respuestas de texto libre (chat). */
    public interface TextCallback {
        void onSuccess(String text);
        void onError(String error);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Dashboard: motivational_message + daily_quote
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Obtiene los textos de IA para el dashboard.
     *
     * FLUJO:
     *   1. Verifica caché → si es válido, llama onSuccess sin red.
     *   2. Construye el prompt con el contexto del usuario.
     *   3. Llama a Gemini via Retrofit (enqueue → hilo de red).
     *   4. Parsea el JSON de la respuesta en el hilo de red.
     *   5. Si algo falla → llama onError con fallback contextual.
     *
     * Los callbacks se ejecutan en el hilo de red de OkHttp.
     * El ViewModel usa postValue() (no setValue()) para actualizar LiveData
     * desde ese hilo hacia el Main thread.
     */
    public void getDashboardContent(CrisisContext ctx, DashboardCallback callback) {

        // ── 1. Verificar caché ────────────────────────────────────────────────
        String key = ctx.getHabitType().name()
                + "_" + ctx.getStreakDays()
                + "_" + ctx.getCurrentMood().name();

        long now = System.currentTimeMillis();
        if (key.equals(cacheKey)
                && cachedDashboard != null
                && (now - cacheTimestampMs) < CACHE_TTL_MS) {
            Log.d(TAG, "Cache hit — key=" + key);
            callback.onSuccess(cachedDashboard);
            return;
        }

        // ── 2. Construir request ──────────────────────────────────────────────
        String prompt = PromptBuilder.buildDashboardPrompt(ctx);
        GeminiRequest request = buildRequest(prompt);

        // ── 3. Llamar a la API ────────────────────────────────────────────────
        GeminiApiService api = RetrofitClient.getInstance().getApiService();

        api.generateContent(BuildConfig.GEMINI_API_KEY, request)
                .enqueue(new Callback<GeminiResponse>() {

                    @Override
                    public void onResponse(Call<GeminiResponse> call,
                                           Response<GeminiResponse> response) {
                        // ── 4. Parsear respuesta ──────────────────────────────
                        if (!response.isSuccessful() || response.body() == null) {
                            String err = "HTTP " + response.code() + " desde Gemini";
                            Log.w(TAG, err);
                            callback.onError(err, getFallbackDashboard(ctx));
                            return;
                        }

                        String rawText = response.body().extractText();
                        if (rawText == null || rawText.isEmpty()) {
                            callback.onError("Respuesta vacía de Gemini",
                                    getFallbackDashboard(ctx));
                            return;
                        }

                        Log.d(TAG, "Gemini raw: " + rawText);
                        DashboardAIContent parsed = parseDashboardJson(rawText);

                        if (parsed == null) {
                            callback.onError("No se pudo parsear el JSON de Gemini",
                                    getFallbackDashboard(ctx));
                            return;
                        }

                        // ── 5. Guardar en caché y devolver ────────────────────
                        cachedDashboard  = parsed;
                        cacheKey         = key;
                        cacheTimestampMs = System.currentTimeMillis();
                        callback.onSuccess(parsed);
                    }

                    @Override
                    public void onFailure(Call<GeminiResponse> call, Throwable t) {
                        // Sin red, timeout, etc.
                        Log.w(TAG, "Error de red: " + t.getMessage());
                        callback.onError(t.getMessage(), getFallbackDashboard(ctx));
                    }
                });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Crisis / Distracción / Familia — respuesta JSON genérica
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Llamada genérica para prompts que devuelven JSON (crisis, distracción, familia).
     * El ViewModel recibe el JSONObject y extrae los campos que necesita.
     */
    public void getJsonResponse(String prompt, JsonCallback callback) {
        GeminiRequest request = buildRequest(prompt);
        GeminiApiService api  = RetrofitClient.getInstance().getApiService();

        api.generateContent(BuildConfig.GEMINI_API_KEY, request)
                .enqueue(new Callback<GeminiResponse>() {
                    @Override
                    public void onResponse(Call<GeminiResponse> call,
                                           Response<GeminiResponse> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            callback.onError("HTTP " + response.code());
                            return;
                        }
                        String rawText = response.body().extractText();
                        if (rawText == null) { callback.onError("Vacío"); return; }

                        try {
                            String clean = rawText
                                    .replace("```json", "")
                                    .replace("```", "")
                                    .trim();
                            callback.onSuccess(new JSONObject(clean));
                        } catch (Exception e) {
                            Log.e(TAG, "Error parseando JSON: " + e.getMessage());
                            callback.onError("Error de parseo: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onFailure(Call<GeminiResponse> call, Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Chat libre — respuesta texto plano
    // ─────────────────────────────────────────────────────────────────────────

    public void getTextResponse(String prompt, TextCallback callback) {
        GeminiRequest request = buildRequest(prompt);
        GeminiApiService api  = RetrofitClient.getInstance().getApiService();

        api.generateContent(BuildConfig.GEMINI_API_KEY, request)
                .enqueue(new Callback<GeminiResponse>() {
                    @Override
                    public void onResponse(Call<GeminiResponse> call,
                                           Response<GeminiResponse> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            callback.onError("HTTP " + response.code());
                            return;
                        }
                        String text = response.body().extractText();
                        if (text == null) { callback.onError("Vacío"); return; }
                        callback.onSuccess(text.trim());
                    }

                    @Override
                    public void onFailure(Call<GeminiResponse> call, Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers privados
    // ─────────────────────────────────────────────────────────────────────────

    /** Construye el GeminiRequest con el prompt y la config estándar. */
    private GeminiRequest buildRequest(String prompt) {
        GeminiRequest.Part       part    = new GeminiRequest.Part(prompt);
        GeminiRequest.Content    content = new GeminiRequest.Content("user",
                Collections.singletonList(part));
        GeminiRequest.GenerationConfig config =
                new GeminiRequest.GenerationConfig(0.85f, 300);
        return new GeminiRequest(
                Collections.singletonList(content),
                config
        );
    }

    /**
     * Parsea el JSON devuelto por Gemini al modelo DashboardAIContent.
     *
     * Gemini a veces devuelve el JSON envuelto en ```json ... ``` aunque
     * el prompt diga que no lo haga. Limpiamos eso primero.
     *
     * @return DashboardAIContent si el JSON es válido, null si falla.
     */
    private DashboardAIContent parseDashboardJson(String rawText) {
        try {
            // Limpia bloques de código markdown que Gemini agrega a veces
            String clean = rawText
                    .replace("```json", "")
                    .replace("```", "")
                    .trim();

            JSONObject json = new JSONObject(clean);

            String motivational = json.optString("motivational_message", "").trim();
            String quote        = json.optString("daily_quote", "").trim();

            if (motivational.isEmpty() || quote.isEmpty()) return null;

            return new DashboardAIContent(motivational, quote);

        } catch (Exception e) {
            Log.e(TAG, "parseDashboardJson falló: " + e.getMessage()
                    + "\nRaw: " + rawText);
            return null;
        }
    }

    /**
     * Fallback contextual LOCAL cuando Gemini no está disponible.
     *
     * Se adapta a los días de racha — no es un array genérico.
     * El usuario nunca ve textos vacíos ni mensajes de error en el dashboard.
     */
    private DashboardAIContent getFallbackDashboard(CrisisContext ctx) {
        int    days     = ctx.getStreakDays();
        String habitStr = ctx.getHabitType().getDisplayName();

        // Mensaje motivacional adaptado a la etapa de la racha
        String motivational;
        if      (days == 0)        motivational = "Hoy empieza tu historia. Cada gran viaje tiene un día 1.";
        else if (days <= 3)        motivational = "Llevas " + days + " días. Los primeros son los más valiosos.";
        else if (days == 7)        motivational = "Una semana completa. Tu cerebro ya está cambiando.";
        else if (days <= 13)       motivational = "Más de una semana. El momentum es tuyo ahora.";
        else if (days <= 29)       motivational = days + " días sin " + habitStr + ". Dos semanas de fuerza real.";
        else if (days <= 89)       motivational = "Un mes o más. Estás reescribiendo quién eres.";
        else                       motivational = days + " días. Extraordinario. Eres una inspiración.";

        // Frase del día rotativa por día del año — 10 opciones de calidad
        String[] quotes = {
                "El primer paso no te lleva a donde quieres ir. Te saca de donde estás.",
                "No se trata de no caer. Se trata de levantarse una vez más de las que caes.",
                "Tu cerebro está sanando silenciosamente mientras tú sigues eligiendo.",
                "La libertad no es la ausencia de tentación. Es la capacidad de elegir.",
                "Cada vez que dices no, le dices sí a la persona que quieres ser.",
                "El cambio no es un evento. Es un proceso diario que no siempre se ve.",
                "Mereces la versión de ti que estás construyendo hoy.",
                "La disciplina es elegirte a ti mismo sobre el impulso del momento.",
                "Lo que haces hoy en silencio resonará mañana en voz alta.",
                "Sanar es un acto valiente. Lo estás haciendo."
        };
        int dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        String quote  = quotes[dayOfYear % quotes.length];

        return new DashboardAIContent(motivational, quote);
    }
}