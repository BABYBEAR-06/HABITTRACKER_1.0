package com.PUCE.habittracker.ui.crisis;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.PUCE.habittracker.R;
import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.CrisisSession;
import com.PUCE.habittracker.data.repository.AuthRepository;
import com.PUCE.habittracker.databinding.ActivityCrisisBinding;
import com.PUCE.habittracker.ui.dashboard.DashboardActivity;
import com.PUCE.habittracker.data.model.AIRequestType;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CrisisActivity — Pantalla de contención emocional.
 *
 * CAMBIOS vs versión Firebase:
 *   - logCrisisAction() escribe en Room (tabla crisis_sessions) en vez de Firestore.
 *   - loadCrisisContent() usa CRISIS_RESPONSES locales (sin conexión necesaria).
 *   - setupHeader() usa DashboardActivity.ADDICTION_CATALOG (fuente única de verdad).
 *   - Sin imports de Firebase.
 */
public class CrisisActivity extends AppCompatActivity {

    public static final String EXTRA_ADDICTION  = "addiction";
    public static final String EXTRA_STREAK     = "streak";
    public static final String EXTRA_MOOD_EMOJI = "mood_emoji";
    public static final String EXTRA_MOOD_LABEL = "mood_label";

    private ActivityCrisisBinding binding;
    private int    userId;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private String addiction = "alcohol";
    private int    streak    = 0;
    private String moodEmoji = "😰";
    private String moodLabel = "Ansioso";

    private CountDownTimer breathingTimer;
    private boolean breathingRunning  = false;
    private int     currentCycle      = 0;
    private int     currentPhaseIndex = 0;

    private static final int      TOTAL_CYCLES   = 4;
    private static final String[] PHASE_NAMES    = {"Inhala", "Mantén", "Exhala"};
    private static final int[]    PHASE_SECONDS  = {4, 7, 8};

    public static final String EXTRA_REQUEST_TYPE = "request_type";


    // ── Respuestas predeterminadas locales (sin red) ──────────────────────────
    private static final Map<String, Map<String, String[]>> CRISIS_RESPONSES =
            new HashMap<String, Map<String, String[]>>() {{
                put("alcohol", new HashMap<String, String[]>() {{
                    put("Ansioso", new String[]{
                            "Entiendo que la ansiedad se siente abrumadora. Tu cuerpo está aprendiendo a manejar el estrés de una nueva manera, y eso toma valentía.",
                            "Sal a caminar 10 minutos. El movimiento físico corta el ciclo de ansiedad.",
                            "\"La ansiedad es energía sin dirección. Dásela a algo que te construya.\""
                    });
                    put("Cansado", new String[]{
                            "El cansancio nos hace más vulnerables al antojo. No tienes que luchar, solo tienes que descansar.",
                            "Prepárate un té caliente y siéntate 5 minutos sin pantallas.",
                            "\"El descanso no es renunciar, es recargar para seguir.\""
                    });
                    put("default", new String[]{
                            "El antojo de beber es solo un impulso: tiene un pico y luego baja. En los próximos minutos disminuirá si no lo alimentas.",
                            "Bebe un vaso grande de agua fría. Llama a alguien de confianza.",
                            "\"Cada vez que resistes, te demuestras que puedes.\""
                    });
                }});
                put("tabaco", new HashMap<String, String[]>() {{
                    put("Ansioso", new String[]{
                            "El cerebro asocia el cigarro con alivio, pero ese alivio es temporal. La respiración profunda calma la ansiedad sin necesidad de fumar.",
                            "Masca chicle sin azúcar y da 20 saltos. El movimiento libera la misma dopamina.",
                            "\"Tu cuerpo sana cada hora que pasa sin humo.\""
                    });
                    put("default", new String[]{
                            "El antojo de fumar dura máximo 5 minutos. Solo necesitas aguantar los próximos 5 minutos.",
                            "Haz el ejercicio de respiración de abajo. Inhalar profundo ocupa los pulmones igual que el cigarro, pero con oxígeno puro.",
                            "\"Cada cigarro que rechazas es una victoria.\""
                    });
                }});
                put("alimentacion", new HashMap<String, String[]>() {{
                    put("default", new String[]{
                            "Identificar que estás en un momento de ansiedad alimentaria ya es un gran paso. Estás siendo consciente.",
                            "Bebe agua tibia lentamente. Espera 10 minutos antes de decidir si tienes hambre real.",
                            "\"La consciencia es el primer paso hacia la libertad.\""
                    });
                }});
                put("digital", new HashMap<String, String[]>() {{
                    put("default", new String[]{
                            "El impulso de abrir redes va a pasar en menos de 5 minutos si no lo alimentas. Las redes están diseñadas para ser adictivas — reconocerlo es tu superpoder.",
                            "Pon el teléfono bocabajo y mira algo a lo lejos por 2 minutos.",
                            "\"Tú controlas la tecnología. Ella no te controla a ti.\""
                    });
                }});
            }};

    // ─────────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCrisisBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        userId = new AuthRepository(this).getLoggedUserId();

        addiction = getIntent().getStringExtra(EXTRA_ADDICTION);
        if (addiction == null) addiction = "alcohol";
        streak    = getIntent().getIntExtra(EXTRA_STREAK, 0);
        moodEmoji = getIntent().getStringExtra(EXTRA_MOOD_EMOJI);
        if (moodEmoji == null) moodEmoji = "😐";
        moodLabel = getIntent().getStringExtra(EXTRA_MOOD_LABEL);
        if (moodLabel == null) moodLabel = "Neutral";
        String requestTypeName = getIntent().getStringExtra(EXTRA_REQUEST_TYPE);
        AIRequestType requestType = AIRequestType.CRISIS; // default
        if (requestTypeName != null) {
            try { requestType = AIRequestType.valueOf(requestTypeName); }
            catch (IllegalArgumentException ignored) {}
        }
        setupToolbar();
        setupHeader();
        setupButtons();
        loadCrisisContent();
    }

    // ── Setup ─────────────────────────────────────────────────────────────────

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null)
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupHeader() {
        String[] meta = DashboardActivity.ADDICTION_CATALOG.getOrDefault(
                addiction, new String[]{"💚", addiction, ""});
        binding.tvAddictionEmoji.setText(meta[0]);
        binding.tvCrisisAddictionName.setText(meta[1]);
        binding.tvCrisisStreakInfo.setText("Racha actual: " + streak + " días");
        binding.tvCrisisMoodEmoji.setText(moodEmoji);
        binding.tvCrisisMoodLabel.setText(moodLabel);
    }

    private void setupButtons() {
        binding.btnStartBreathing.setOnClickListener(v -> {
            if (breathingRunning) stopBreathing();
            else startBreathing();
        });
        binding.btnDistractionDone.setOnClickListener(v -> {
            binding.btnDistractionDone.setText("✓ ¡Bien hecho!");
            binding.btnDistractionDone.setEnabled(false);
            logCrisisAction("distraction_done");
        });
        binding.btnFeelBetter.setOnClickListener(v -> {
            logCrisisAction("feel_better");
            finish();
        });
        binding.btnNewRecommendation.setOnClickListener(v -> loadCrisisContent());
    }

    // ── Contenido de crisis (local, sin red) ──────────────────────────────────

    private void loadCrisisContent() {
        resetToLoadingState();
        showPredefinedContent();
    }

    private void showPredefinedContent() {
        Map<String, String[]> addictionResponses =
                CRISIS_RESPONSES.getOrDefault(addiction, CRISIS_RESPONSES.get("alcohol"));

        String[] response = addictionResponses != null
                ? addictionResponses.getOrDefault(moodLabel,
                addictionResponses.getOrDefault("default",
                        new String[]{"Estás haciendo lo correcto.",
                                "Respira profundo 3 veces.",
                                "\"Esto también pasará.\""}))
                : new String[]{"Estás haciendo lo correcto.",
                "Respira profundo.", "\"Esto pasará.\""};

        showCrisisContent(
                response.length > 0 ? response[0] : "",
                response.length > 1 ? response[1] : "",
                response.length > 2 ? response[2] : ""
        );
    }

    private void showCrisisContent(String supportMsg, String distraction, String quote) {
        binding.progressMessage.setVisibility(View.GONE);
        binding.tvSupportMessage.setText(supportMsg);
        binding.tvSupportMessage.setVisibility(View.VISIBLE);

        binding.tvSupportMessage.postDelayed(() -> revealCard(binding.cardBreathing),   600);
        binding.tvSupportMessage.postDelayed(() -> {
            binding.tvDistractionAction.setText(distraction);
            revealCard(binding.cardDistraction);
        }, 1200);
        binding.tvSupportMessage.postDelayed(() -> {
            binding.tvMotivationalQuote.setText(quote);
            revealCard(binding.cardQuote);
        }, 1800);
        binding.tvSupportMessage.postDelayed(() -> {
            binding.btnFeelBetter.setVisibility(View.VISIBLE);
            binding.btnNewRecommendation.setVisibility(View.VISIBLE);
            fadeIn(binding.btnFeelBetter);
            fadeIn(binding.btnNewRecommendation);
        }, 2400);
    }

    private void resetToLoadingState() {
        binding.progressMessage.setVisibility(View.VISIBLE);
        binding.tvSupportMessage.setVisibility(View.GONE);
        binding.cardBreathing.setVisibility(View.GONE);
        binding.cardDistraction.setVisibility(View.GONE);
        binding.cardQuote.setVisibility(View.GONE);
        binding.btnFeelBetter.setVisibility(View.GONE);
        binding.btnNewRecommendation.setVisibility(View.GONE);
        stopBreathing();
    }

    // ── Ejercicio de respiración 4-7-8 ───────────────────────────────────────

    private void startBreathing() {
        breathingRunning  = true;
        currentPhaseIndex = 0;
        currentCycle      = 1;
        binding.btnStartBreathing.setText("Pausar");
        runBreathingPhase();
    }

    private void runBreathingPhase() {
        if (!breathingRunning) return;
        if (currentCycle > TOTAL_CYCLES) { onBreathingComplete(); return; }

        String  phaseName  = PHASE_NAMES[currentPhaseIndex];
        int     phaseSecs  = PHASE_SECONDS[currentPhaseIndex];
        boolean isInhale   = currentPhaseIndex == 0;
        boolean isExhale   = currentPhaseIndex == 2;

        binding.tvBreathingInstruction.setText(phaseName);
        binding.tvBreathingPhase.setText(
                "Técnica 4-7-8 · Ciclo " + currentCycle + " de " + TOTAL_CYCLES);
        animateBreathingCircle(isInhale, isExhale, phaseSecs);

        breathingTimer = new CountDownTimer(phaseSecs * 1000L, 1000) {
            @Override public void onTick(long ms) {
                binding.tvBreathingSeconds.setText(String.valueOf((ms / 1000) + 1));
            }
            @Override public void onFinish() {
                binding.tvBreathingSeconds.setText("0");
                currentPhaseIndex++;
                if (currentPhaseIndex >= PHASE_NAMES.length) {
                    currentPhaseIndex = 0;
                    currentCycle++;
                }
                runBreathingPhase();
            }
        }.start();
    }

    private void animateBreathingCircle(boolean isInhale, boolean isExhale, int secs) {
        float from = isInhale ? 0.6f : 1.0f;
        float to   = isInhale ? 1.0f : (isExhale ? 0.6f : 1.0f);
        ObjectAnimator sx = ObjectAnimator.ofFloat(binding.breathingCircleOuter, "scaleX", from, to);
        ObjectAnimator sy = ObjectAnimator.ofFloat(binding.breathingCircleOuter, "scaleY", from, to);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy);
        set.setDuration(secs * 1000L);
        set.setInterpolator(new AccelerateDecelerateInterpolator());
        set.start();
        int color = isInhale ? 0xFF66BB6A : isExhale ? 0xFF42A5F5 : 0xFFFFA726;
        binding.breathingCircleInner.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color));
    }

    private void stopBreathing() {
        breathingRunning = false;
        if (breathingTimer != null) breathingTimer.cancel();
        binding.btnStartBreathing.setText("Iniciar respiración");
        binding.breathingCircleOuter.setScaleX(1f);
        binding.breathingCircleOuter.setScaleY(1f);
        binding.tvBreathingSeconds.setText("4");
        binding.tvBreathingInstruction.setText("Inhala");
    }

    private void onBreathingComplete() {
        breathingRunning = false;
        binding.tvBreathingInstruction.setText("¡Listo!");
        binding.tvBreathingPhase.setText("Completaste los 4 ciclos 🎉");
        binding.btnStartBreathing.setText("Repetir");
        logCrisisAction("breathing_completed");
    }

    // ── Registro en Room (sin Firebase) ──────────────────────────────────────

    /**
     * Guarda la sesión de crisis en la tabla crisis_sessions de Room.
     * Reemplaza la escritura en Firestore.
     */
    private void logCrisisAction(String action) {
        if (userId == -1) return;
        executor.execute(() -> {
            CrisisSession session = new CrisisSession();
            session.userId       = userId;
            session.addictionKey = addiction;
            session.streak       = streak;
            session.moodLabel    = moodLabel;
            session.action       = action;
            session.timestamp    = System.currentTimeMillis();
            AppDatabase.getInstance(this).crisisSessionDao().insertSession(session);
        });
    }

    // ── Animaciones ───────────────────────────────────────────────────────────

    private void revealCard(View card) {
        card.setVisibility(View.VISIBLE);
        card.setAlpha(0f);
        card.setTranslationY(30f);
        card.animate().alpha(1f).translationY(0f).setDuration(400)
                .setInterpolator(new AccelerateDecelerateInterpolator()).start();
    }

    private void fadeIn(View view) {
        view.setAlpha(0f);
        view.animate().alpha(1f).setDuration(400).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (breathingTimer != null) breathingTimer.cancel();
        executor.shutdownNow();
        binding = null;
    }
}