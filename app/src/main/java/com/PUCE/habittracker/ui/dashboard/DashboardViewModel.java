// ui/dashboard/DashboardViewModel.java
package com.PUCE.habittracker.ui.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.PUCE.habittracker.data.model.CrisisContext;
import com.PUCE.habittracker.data.model.DashboardAIContent;
import com.PUCE.habittracker.data.repository.GeminiRepository;

import java.util.Calendar;

/**
 * DashboardViewModel — Java puro, integración con Gemini via callbacks.
 *
 * ARQUITECTURA MVVM:
 *   · Este ViewModel NO toca Views ni Fragments.
 *   · El Fragment observa los LiveData y actualiza la UI.
 *   · Toda llamada a red pasa por GeminiRepository (nunca directamente al ApiService).
 *
 * FLUJO DE IA:
 *   1. El Fragment llama loadAIContent(habitType, streak, mood).
 *   2. ViewModel actualiza isAILoading = true → Fragment muestra shimmer.
 *   3. GeminiRepository llama a Gemini y devuelve el resultado via callback.
 *   4. El callback usa postValue() (hilo de red → Main thread).
 *   5. isAILoading = false → shimmer se oculta, textos aparecen.
 *
 * ANTI-CRASH:
 *   · postValue() es thread-safe (usamos postValue, no setValue, en callbacks).
 *   · GeminiRepository siempre devuelve un fallback en onError → nunca null.
 *   · Los LiveData de texto inician con "" → shimmer cubre el vacío.
 */
public class DashboardViewModel extends AndroidViewModel {

    // ── Repositorio de IA ─────────────────────────────────────────────────────
    private final GeminiRepository geminiRepository;

    // ── LiveData públicos — el Fragment los observa ───────────────────────────

    /** Saludo según la hora: "Buenos días 🌿", "Buenas tardes ☀️", etc. */
    public final MutableLiveData<String> greetingText = new MutableLiveData<>("");

    /** Inicial del nombre del usuario para el avatar: "A", "R", etc. */
    public final MutableLiveData<String> userInitial  = new MutableLiveData<>("U");

    /** Nombre completo del usuario para mostrar en saludo. */
    public final MutableLiveData<String> userName     = new MutableLiveData<>("");

    // ── Racha ─────────────────────────────────────────────────────────────────
    public final MutableLiveData<Integer> streakDays       = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> goalDays         = new MutableLiveData<>(30);
    public final MutableLiveData<String>  activeHabitLabel = new MutableLiveData<>("Selecciona un hábito");
    public final MutableLiveData<String>  goalProgressText = new MutableLiveData<>("Meta: 0 / 30 días");

    // ── Textos generados por Gemini ───────────────────────────────────────────

    /**
     * Mensaje motivacional dentro del hero card (debajo del número de días).
     * "" mientras Gemini carga → Fragment muestra shimmer skeleton.
     * Se llena con la respuesta de Gemini o el fallback contextual.
     */
    public final MutableLiveData<String> motivationalMessage = new MutableLiveData<>("");

    /**
     * Frase reflexiva del día al fondo del dashboard.
     * Mismo comportamiento que motivationalMessage.
     */
    public final MutableLiveData<String> dailyQuote = new MutableLiveData<>("");

    /**
     * true mientras Gemini está procesando.
     * DashboardFragment lo observa para mostrar/ocultar el shimmer skeleton.
     */
    public final MutableLiveData<Boolean> isAILoading = new MutableLiveData<>(false);

    // ── Stats globales ────────────────────────────────────────────────────────
    public final MutableLiveData<Integer> noRelapsePercent  = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> bestStreak        = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> activeHabitsCount = new MutableLiveData<>(0);

    // ── Mood ──────────────────────────────────────────────────────────────────
    public final MutableLiveData<CrisisContext.MoodType> selectedMood = new MutableLiveData<>();

    // ── Carrusel ──────────────────────────────────────────────────────────────
    public final MutableLiveData<String>  alcoholMoneySaved       = new MutableLiveData<>("$0.00");
    public final MutableLiveData<Integer> alcoholStreakDays        = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> tobaccoCigarettesAvoided = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> tobaccoLungsProgress     = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> tobaccoStreakDays        = new MutableLiveData<>(0);
    public final MutableLiveData<String>  digitalScreenTime        = new MutableLiveData<>("0h 0min");
    public final MutableLiveData<Integer> digitalStreakDays        = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> foodEpisodesCount        = new MutableLiveData<>(0);
    public final MutableLiveData<Integer> foodStreakDays           = new MutableLiveData<>(0);

    // ── Hábito activo (para Safe Args a CrisisFragment) ──────────────────────
    public final MutableLiveData<CrisisContext.HabitType> activeHabit =
            new MutableLiveData<>(CrisisContext.HabitType.ALCOHOL);

    // ── Error handler ─────────────────────────────────────────────────────────
    public final MutableLiveData<String> errorMessage = new MutableLiveData<>(null);

    // ─────────────────────────────────────────────────────────────────────────
    // Constructor
    // ─────────────────────────────────────────────────────────────────────────

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        geminiRepository = GeminiRepository.getInstance();
        loadGreeting();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Métodos públicos — llamados desde DashboardFragment
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Carga el contenido de IA para el dashboard.
     *
     * CUÁNDO llamar este método:
     *   · Cuando se conocen el hábito activo y la racha (después de cargar Firestore).
     *   · Cuando el usuario cambia el mood (para regenerar con nuevo contexto).
     *
     * El Fragment llama esto desde:
     *   · onViewCreated() → después de cargar los datos del usuario
     *   · setupMoodSelector() → cuando el usuario toca una mood card
     *
     * @param habitType  HabitType activo del usuario
     * @param streak     Días de racha actual
     * @param mood       Estado de ánimo seleccionado
     * @param uName      Nombre del usuario (para personalizar el prompt)
     */
    public void loadAIContent(
            CrisisContext.HabitType habitType,
            int streak,
            CrisisContext.MoodType mood,
            String uName
    ) {
        // Muestra shimmer mientras carga
        isAILoading.postValue(true);

        // Construye el contexto completo del usuario
        CrisisContext ctx = new CrisisContext.Builder()
                .userName(uName != null ? uName : "Usuario")
                .habitType(habitType)
                .streakDays(streak)
                .currentMood(mood)
                .build();

        // Llama al repositorio — el callback se ejecuta en el hilo de red
        geminiRepository.getDashboardContent(ctx, new GeminiRepository.DashboardCallback() {

            @Override
            public void onSuccess(DashboardAIContent content) {
                // postValue() es thread-safe: actualiza LiveData desde el hilo de red
                motivationalMessage.postValue(content.getMotivationalMessage());
                dailyQuote.postValue(content.getDailyQuote());
                isAILoading.postValue(false);
            }

            @Override
            public void onError(String error, DashboardAIContent fallback) {
                // El repositorio siempre provee un fallback contextual — nunca null
                motivationalMessage.postValue(fallback.getMotivationalMessage());
                dailyQuote.postValue(fallback.getDailyQuote());
                isAILoading.postValue(false);
                // No mostramos error al usuario en los textos motivacionales
                // El Snackbar solo aparece si el Fragment decide mostrarlo
            }
        });
    }

    /**
     * El usuario selecciona un nuevo estado de ánimo.
     * Actualiza el selectedMood Y regenera el contenido de IA.
     *
     * @param mood       Nuevo mood seleccionado
     * @param habitType  Hábito activo (necesario para el prompt)
     * @param streak     Racha actual (necesario para el prompt)
     * @param uName      Nombre del usuario
     */
    public void onMoodSelected(
            CrisisContext.MoodType mood,
            CrisisContext.HabitType habitType,
            int streak,
            String uName
    ) {
        selectedMood.setValue(mood);
        // Regenera el contenido de IA con el nuevo mood
        loadAIContent(habitType, streak, mood, uName);
    }

    /**
     * Registra una recaída: resetea la racha a 0 y persiste en Firestore.
     * TODO: conectar con HabitRepository.registerRelapse() cuando esté implementado.
     */
    public void registerRelapse() {
        streakDays.setValue(0);
        goalProgressText.setValue("Meta: 0 / " + goalDays.getValue() + " días");
        motivationalMessage.setValue("Hoy empieza tu historia de nuevo. Día 1 es valiente.");
        // Recarga el contenido de IA para reflejar el reset
        CrisisContext.HabitType habit = activeHabit.getValue();
        String uName = userName.getValue();
        if (habit != null) {
            loadAIContent(habit, 0, CrisisContext.MoodType.CALM, uName);
        }
    }

    /** Incrementa el contador de episodios de ansiedad alimentaria del día. */
    public void incrementFoodEpisode() {
        Integer current = foodEpisodesCount.getValue();
        foodEpisodesCount.setValue(current != null ? current + 1 : 1);
        // TODO: persistir en Firestore via HabitRepository
    }

    /** Decrementa el contador (mínimo 0). */
    public void decrementFoodEpisode() {
        Integer current = foodEpisodesCount.getValue();
        if (current != null && current > 0) {
            foodEpisodesCount.setValue(current - 1);
            // TODO: persistir en Firestore via HabitRepository
        }
    }

    /** Limpia el error después de mostrarlo en el Snackbar. */
    public void clearError() {
        errorMessage.setValue(null);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers privados
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Calcula el saludo según la hora del día.
     * Se llama en el constructor — no requiere Firestore.
     */
    private void loadGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;
        if      (hour >= 5  && hour < 12) greeting = "Buenos días 🌿";
        else if (hour >= 12 && hour < 19) greeting = "Buenas tardes ☀️";
        else                              greeting  = "Buenas noches 🌙";
        greetingText.setValue(greeting);
    }
}