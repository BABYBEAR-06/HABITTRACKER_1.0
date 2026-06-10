package com.PUCE.habittracker.ui.dashboard;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import com.PUCE.habittracker.R;
import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.DailyLog;
import com.PUCE.habittracker.data.entities.UserAddiction;
import com.PUCE.habittracker.data.repository.AuthRepository;
import com.PUCE.habittracker.data.repository.StreakRepository;
import com.PUCE.habittracker.databinding.ActivityDashboardBinding;
import com.PUCE.habittracker.ui.crisis.CrisisActivity;
import com.PUCE.habittracker.utils.BlockRulesManager;
import com.PUCE.habittracker.utils.PermissionHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * DashboardActivity — Pantalla principal de HabitGuard.
 *
 * ARQUITECTURA: sin Firebase. Toda la persistencia usa Room (SQLite local).
 *
 * BOTONES DE APOYO (3 tipos diferenciados):
 *   btnCrisis           → CrisisActivity con REQUEST_TYPE = CRISIS (rojo, urgente)
 *   btnDistraction      → CrisisActivity con REQUEST_TYPE = DISTRACTION (verde, ligero)
 *   btnFamilyMotivation → CrisisActivity con REQUEST_TYPE = FAMILY_MOTIVATION (card blanca)
 */
public class DashboardActivity extends AppCompatActivity {

    private ActivityDashboardBinding binding;
    private AppDatabase      db;
    private AuthRepository   authRepository;
    private StreakRepository  streakRepository;
    private int              userId;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // ── Estado de la UI ───────────────────────────────────────────────────────
    private String currentAddiction = "";
    private String currentMoodEmoji = "😐";
    private String currentMoodLabel = "Neutral";
    private int    currentStreak    = 0;
    private int    bestStreak       = 0;
    private int    goalDays         = 30;
    private List<String> userAddictions = new ArrayList<>();

    // ── CATÁLOGO FIJO (fuente de verdad única del proyecto) ───────────────────
    public static final Map<String, String[]> ADDICTION_CATALOG =
            new java.util.LinkedHashMap<String, String[]>() {{
                put("alcohol",      new String[]{"🍺", "Alcohol",       "Bebidas alcohólicas"});
                put("tabaco",       new String[]{"🚬", "Tabaco / Vape", "Cigarros y vaporizadores"});
                put("digital",      new String[]{"📱", "Digital",       "Redes • Compras • Juegos"});
                put("alimentacion", new String[]{"🍔", "Alimentación",  "Comida compulsiva"});
            }};

    private static final Map<String, String[]> TIPS = new HashMap<String, String[]>() {{
        put("alcohol", new String[]{
                "Cuando sientas el antojo, espera 15 minutos. El impulso pasará.",
                "Bebe agua con gas en vez de alcohol en reuniones sociales.",
                "Llama a un amigo cuando sientas el deseo de beber.",
                "Recuerda por qué empezaste este camino. Tu razón importa."
        });
        put("tabaco", new String[]{
                "Cuando sientas el antojo, bebe agua fría lentamente.",
                "Mastica chicle sin azúcar para reducir el antojo oral.",
                "Haz 10 respiraciones profundas: inhala 4s, exhala 6s.",
                "El antojo dura máximo 5 minutos. ¡Puedes esperar!"
        });
        put("alimentacion", new String[]{
                "Antes de comer por ansiedad, bebe agua y espera 10 minutos.",
                "Come despacio: tu cerebro tarda 20 min en sentirse satisfecho.",
                "Si tienes ansiedad, sal a caminar 5 minutos.",
                "Identifica si tienes hambre real o emocional antes de comer."
        });
        put("digital", new String[]{
                "Activa el modo No molestar para resistir notificaciones.",
                "Pon el teléfono en otra habitación cuando estudies.",
                "Por cada hora de pantalla, toma 5 min de descanso visual.",
                "Reemplaza el scroll con una actividad de 5 minutos."
        });
    }};

    private static final Map<String, Double> DAILY_COST = new HashMap<String, Double>() {{
        put("alcohol",      5.0);
        put("tabaco",       3.0);
        put("alimentacion", 4.0);
    }};

    private static final int CIGARETTES_PER_DAY = 10;

    // ─────────────────────────────────────────────────────────────────────────
    // CICLO DE VIDA
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db               = AppDatabase.getInstance(this);
        authRepository   = new AuthRepository(this);
        streakRepository = new StreakRepository(this);
        userId           = authRepository.getLoggedUserId();

        if (userId == -1) {
            startActivity(new Intent(this,
                    com.PUCE.habittracker.ui.auth.LoginActivity.class));
            finish();
            return;
        }

        setupButtons();
        setupBottomNavigation();
        loadUserProfile();
        observeUserAddictions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentAddiction.equals("digital")) updateDigitalStats();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
        binding = null;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PERFIL DE USUARIO
    // ─────────────────────────────────────────────────────────────────────────

    private void loadUserProfile() {
        db.userDao().getUserById(userId).observe(this, user -> {
            if (user == null) return;
            if (user.name != null && !user.name.isEmpty()) {
                binding.tvGreeting.setText("¡Hola, " + user.name + "!");
                binding.tvUserAvatar.setText(
                        String.valueOf(user.name.charAt(0)).toUpperCase());
            }
            goalDays = user.goalDays;
            String today = new SimpleDateFormat("EEEE d 'de' MMMM",
                    new Locale("es", "ES")).format(new Date());
            binding.tvMotivationalDate.setText(capitalize(today));
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ADICCIONES
    // ─────────────────────────────────────────────────────────────────────────

    private void observeUserAddictions() {
        db.userDao().getUserAddictions(userId).observe(this, addictions -> {
            if (addictions == null || addictions.isEmpty()) return;
            userAddictions = new ArrayList<>(addictions);
            buildAddictionChips(addictions);
        });
    }

    private void buildAddictionChips(List<String> addictions) {
        binding.chipGroupAddictions.removeAllViews();

        Map<String, String> chipLabels = new java.util.LinkedHashMap<>();
        chipLabels.put("alcohol",      "🍺 Alcohol");
        chipLabels.put("tabaco",       "🚬 Tabaco");
        chipLabels.put("digital",      "📱 Digital");
        chipLabels.put("alimentacion", "🍔 Alimentación");

        boolean first = true;
        for (String addiction : addictions) {
            Chip chip = new Chip(this);
            chip.setText(chipLabels.getOrDefault(addiction, addiction));
            chip.setCheckable(true);
            chip.setChecked(first);
            chip.setChipBackgroundColorResource(R.color.chip_selector);
            final String key = addiction;
            chip.setOnCheckedChangeListener((btn, isChecked) -> {
                if (isChecked) loadAddictionContent(key);
            });
            binding.chipGroupAddictions.addView(chip);
            if (first) { loadAddictionContent(addiction); first = false; }
        }
        updateFabVisibility();
    }

    private void updateFabVisibility() {
        boolean hasMore = false;
        for (String key : ADDICTION_CATALOG.keySet()) {
            if (!userAddictions.contains(key)) { hasMore = true; break; }
        }
        if (hasMore) binding.fabAddAddiction.show();
        else         binding.fabAddAddiction.hide();
    }

    private void openAddAddictionSheet() {
        AddAddictionBottomSheet sheet =
                AddAddictionBottomSheet.newInstance(userAddictions);
        sheet.setOnAddictionSelectedListener(newAddiction -> {
            executor.execute(() -> {
                UserAddiction ua = new UserAddiction();
                ua.userId       = userId;
                ua.addictionKey = newAddiction;
                ua.createdAt    = System.currentTimeMillis();
                db.userDao().insertAddiction(ua);
                streakRepository.initStreak(userId, newAddiction, goalDays);
                runOnUiThread(() ->
                        showSnackbar("¡Hábito agregado! Empieza a monitorear hoy 💚"));
            });
        });
        sheet.show(getSupportFragmentManager(), AddAddictionBottomSheet.TAG);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CONTENIDO DINÁMICO POR ADICCIÓN
    // ─────────────────────────────────────────────────────────────────────────

    private void loadAddictionContent(String addictionType) {
        currentAddiction = addictionType;
        hideAllDynamicCards();
        switch (addictionType) {
            case "alcohol":      binding.cardDynamicAlcohol.setVisibility(View.VISIBLE);  break;
            case "tabaco":       binding.cardDynamicTabaco.setVisibility(View.VISIBLE);   break;
            case "alimentacion": binding.cardDynamicAlimento.setVisibility(View.VISIBLE); break;
            case "digital":
                binding.cardDynamicDigital.setVisibility(View.VISIBLE);
                updateDigitalStats();
                break;
        }
        observeStreakData(addictionType);
        loadDailyQuote(addictionType);
        if (addictionType.equals("alimentacion")) observeAlimentoEpisodes();
    }

    private void hideAllDynamicCards() {
        binding.cardDynamicAlcohol.setVisibility(View.GONE);
        binding.cardDynamicTabaco.setVisibility(View.GONE);
        binding.cardDynamicAlimento.setVisibility(View.GONE);
        binding.cardDynamicDigital.setVisibility(View.GONE);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // RACHA
    // ─────────────────────────────────────────────────────────────────────────

    private void observeStreakData(String addictionType) {
        db.streakDao().getStreak(userId, addictionType).observe(this, streak -> {
            if (streak == null) return;
            currentStreak = streak.currentStreak;
            bestStreak    = streak.bestStreak;
            goalDays      = streak.goalDays;
            updateStreakUI();
            updateAddictionSpecificStats(addictionType);
        });
    }

    private void updateStreakUI() {
        binding.tvStreakNumber.setText(String.valueOf(currentStreak));
        binding.tvBestStreak.setText(String.valueOf(bestStreak));
        binding.tvGoalProgress.setText("Meta: " + currentStreak + " / " + goalDays + " días");
        int progress = goalDays > 0 ? Math.min(100, (currentStreak * 100) / goalDays) : 0;
        binding.streakProgress.setProgressCompat(progress, true);
        binding.tvMotivationalMessage.setText(getMotivationalMessage(currentStreak));
        int daysInMonth      = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        int noRelapsePercent = daysInMonth > 0
                ? Math.min(100, (currentStreak * 100) / daysInMonth) : 0;
        binding.tvNoRelapse.setText(noRelapsePercent + "%");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ESTADÍSTICAS POR ADICCIÓN
    // ─────────────────────────────────────────────────────────────────────────

    private void updateAddictionSpecificStats(String type) {
        int dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        String[] tips  = TIPS.getOrDefault(type, new String[]{"¡Sigue adelante!"});
        String tip     = tips[dayOfMonth % tips.length];
        switch (type) {
            case "alcohol":
                double moneySavedAlc = currentStreak * DAILY_COST.getOrDefault("alcohol", 5.0);
                binding.tvAlcoholMoneySaved.setText(String.format("$%.2f", moneySavedAlc));
                binding.tvAlcoholTip.setText(tip);
                break;
            case "tabaco":
                binding.tvTabacoCigarettes.setText(
                        String.valueOf(currentStreak * CIGARETTES_PER_DAY));
                binding.tvTabacoMoney.setText(String.format("$%d",
                        (int)(currentStreak * DAILY_COST.getOrDefault("tabaco", 3.0))));
                binding.tvTabacoTip.setText(tip);
                updateLungsProgress();
                break;
            case "alimentacion":
                binding.tvAlimentoTip.setText(tip);
                break;
        }
    }

    private void updateLungsProgress() {
        int progress; String status;
        if      (currentStreak == 0) { progress = 0;   status = "Hoy es el primer día. ¡El mejor momento es ahora!"; }
        else if (currentStreak < 3)  { progress = 10;  status = "Tu presión arterial ya está mejorando."; }
        else if (currentStreak < 14) { progress = 30;  status = "La circulación mejora. Caminar se vuelve más fácil."; }
        else if (currentStreak < 30) { progress = 55;  status = "Los cilios pulmonares se están recuperando."; }
        else if (currentStreak < 90) { progress = 75;  status = "Tu función pulmonar mejoró significativamente."; }
        else                         { progress = 100; status = "¡Recuperación pulmonar completa! Increíble logro."; }
        binding.progressLungs.setProgressCompat(progress, true);
        binding.tvLungsStatus.setText(status);
    }

    private void observeAlimentoEpisodes() {
        String today = new SimpleDateFormat("yyyy-MM-dd",
                Locale.getDefault()).format(new Date());
        db.dailyLogDao().getEpisodesToday(userId, today).observe(this, episodes -> {
            if (episodes != null)
                binding.tvAlimentoEpisodes.setText(String.valueOf(episodes));
        });
    }

    private void loadDailyQuote(String addictionType) {
        String[] tips = TIPS.getOrDefault(addictionType,
                new String[]{"¡Cada día sin recaída es una victoria!"});
        int day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        binding.tvDailyQuote.setText(tips[day % tips.length]);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DIGITAL
    // ─────────────────────────────────────────────────────────────────────────

    private void updateDigitalStats() {
        boolean hasActiveBlocks = !BlockRulesManager.getInstance(this)
                .getBlockedPackages().isEmpty();
        if (hasActiveBlocks) {
            binding.tvBlockStatus.setText("● Activo");
            binding.tvBlockStatus.setTextColor(getColor(R.color.green_dark));
            binding.tvBlockStatus.setBackgroundResource(R.drawable.bg_badge_active);
        } else {
            binding.tvBlockStatus.setText("● Inactivo");
            binding.tvBlockStatus.setTextColor(getColor(R.color.gray_medium));
            binding.tvBlockStatus.setBackgroundResource(R.drawable.bg_badge_pending);
        }
        if (!PermissionHelper.hasUsageStatsPermission(this)) {
            binding.tvScreenTime.setText("Activar permiso");
            return;
        }
        UsageStatsManager mgr =
                (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        if (mgr == null) return;
        Map<String, UsageStats> usageMap = mgr.queryAndAggregateUsageStats(
                getMidnightTimestamp(), System.currentTimeMillis());
        long totalMs = 0;
        for (UsageStats stats : usageMap.values()) {
            if (!stats.getPackageName().equals(getPackageName()))
                totalMs += stats.getTotalTimeInForeground();
        }
        binding.tvScreenTime.setText(
                TimeUnit.MILLISECONDS.toHours(totalMs) + "h " +
                        TimeUnit.MILLISECONDS.toMinutes(totalMs) % 60 + "min");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // BOTONES — setupButtons() con los 3 botones de apoyo integrados
    // ─────────────────────────────────────────────────────────────────────────

    private void setupButtons() {
        // ── FAB agregar adicción ──────────────────────────────────────────────
        binding.fabAddAddiction.setOnClickListener(v -> openAddAddictionSheet());

        // ── BOTÓN 1: CRISIS — rojo, urgente, contención emocional ────────────
        binding.btnCrisis.setOnClickListener(v ->
                launchCrisisActivity("CRISIS"));

        // ── BOTÓN 2: DISTRACCIÓN — verde, ligero, actividades rápidas ────────
        binding.btnDistraction.setOnClickListener(v ->
                launchCrisisActivity("DISTRACTION"));

        // ── BOTÓN 3: FAMILIA — card blanca, mensaje motivacional personalizado
        binding.btnFamilyMotivation.setOnClickListener(v ->
                launchCrisisActivity("FAMILY_MOTIVATION"));

        // ── Registrar recaída ─────────────────────────────────────────────────
        binding.btnRegisterRelapse.setOnClickListener(v -> confirmRelapse());

        // ── Selector de estado de ánimo ───────────────────────────────────────
        binding.cardMoodCalm.setOnClickListener(v ->
                selectMood("😌", "Calma",   binding.cardMoodCalm));
        binding.cardMoodAnxious.setOnClickListener(v ->
                selectMood("😰", "Ansioso", binding.cardMoodAnxious));
        binding.cardMoodStrong.setOnClickListener(v ->
                selectMood("💪", "Fuerte",  binding.cardMoodStrong));
        binding.cardMoodTired.setOnClickListener(v ->
                selectMood("😴", "Cansado", binding.cardMoodTired));

        // ── Bloqueo digital ───────────────────────────────────────────────────
        binding.btnActivateBlock.setOnClickListener(v -> {
            int hours = getSelectedBlockHours();
            if (hours == 0) { showSnackbar("Selecciona cuánto tiempo bloquear"); return; }
            BlockRulesManager mgr = BlockRulesManager.getInstance(this);
            mgr.blockCategory("redes",   hours);
            mgr.blockCategory("compras", hours);
            mgr.blockCategory("juegos",  hours);
            showSnackbar("Apps bloqueadas por " + hours + "h 🛡️");
            updateDigitalStats();
        });

        // ── Episodios de alimentación ─────────────────────────────────────────
        binding.btnAlimentoPlus.setOnClickListener(v  -> updateEpisodesCount(+1));
        binding.btnAlimentoMinus.setOnClickListener(v -> updateEpisodesCount(-1));

        // ── Configuración ─────────────────────────────────────────────────────
        binding.btnSettings.setOnClickListener(v ->
                showSnackbar("Configuración próximamente"));
    }

    private void selectMood(String emoji, String label,
                            com.google.android.material.card.MaterialCardView selectedCard) {
        currentMoodEmoji = emoji;
        currentMoodLabel = label;

        int strokeNormal   = getResources().getDimensionPixelSize(
                com.google.android.material.R.dimen.m3_comp_outlined_card_outline_width);
        int strokeSelected = (int)(2.5f * getResources().getDisplayMetrics().density);
        int colorNormal    = getColor(R.color.green_light);

        binding.cardMoodCalm.setStrokeColor(colorNormal);
        binding.cardMoodCalm.setStrokeWidth(strokeNormal);
        binding.cardMoodAnxious.setStrokeColor(colorNormal);
        binding.cardMoodAnxious.setStrokeWidth(strokeNormal);
        binding.cardMoodStrong.setStrokeColor(colorNormal);
        binding.cardMoodStrong.setStrokeWidth(strokeNormal);
        binding.cardMoodTired.setStrokeColor(colorNormal);
        binding.cardMoodTired.setStrokeWidth(strokeNormal);

        selectedCard.setStrokeColor(getColor(R.color.green_primary));
        selectedCard.setStrokeWidth(strokeSelected);
        selectedCard.setCardBackgroundColor(getColor(R.color.green_light));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // RECAÍDA
    // ─────────────────────────────────────────────────────────────────────────

    private void confirmRelapse() {
        if (currentAddiction.isEmpty()) {
            showSnackbar("Selecciona un hábito primero"); return;
        }
        String[] meta = ADDICTION_CATALOG.getOrDefault(currentAddiction,
                new String[]{"❓", currentAddiction, ""});
        String addictionName = meta[1];

        String msg = currentStreak > 0
                ? "Vas " + currentStreak + " día(s) sin " + addictionName.toLowerCase()
                  + ". Al confirmar, tu racha se reiniciará a 0.\n\nRecuerda: una recaída no borra tu progreso."
                : "¿Quieres registrar un episodio de " + addictionName.toLowerCase()
                  + " hoy?\n\nRegistrarlo con honestidad es un acto de valentía.";

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Registrar recaída")
                .setMessage(msg)
                .setIcon(R.drawable.ic_warning)
                .setPositiveButton("Sí, registrar", (d, w) ->
                        saveRelapseToRoom(addictionName))
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Necesito apoyo 💚", (d, w) -> {
                    saveRelapseToRoom(addictionName);
                    launchCrisisActivity("CRISIS");
                })
                .setCancelable(true)
                .show();
    }

    private void saveRelapseToRoom(String addictionName) {
        streakRepository.registerRelapse(
                userId, currentAddiction, addictionName,
                currentMoodEmoji, currentMoodLabel, currentStreak);
        showSnackbar("Recaída registrada. ¡Mañana es un nuevo comienzo! 💚");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ALIMENTACIÓN
    // ─────────────────────────────────────────────────────────────────────────

    private void updateEpisodesCount(int delta) {
        String today = new SimpleDateFormat("yyyy-MM-dd",
                Locale.getDefault()).format(new Date());
        executor.execute(() -> {
            DailyLog log = db.dailyLogDao().getLogSync(userId, "alimentacion", today);
            if (log == null) {
                log = new DailyLog();
                log.userId       = userId;
                log.addictionKey = "alimentacion";
                log.date         = today;
            }
            log.episodes  = Math.max(0, log.episodes + delta);
            log.timestamp = System.currentTimeMillis();
            db.dailyLogDao().upsertLog(log);
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // NAVEGACIÓN
    // ─────────────────────────────────────────────────────────────────────────

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_stats) {
                startActivity(new Intent(this,
                        com.PUCE.habittracker.ui.stats.StatsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            if (id == R.id.nav_crisis) { launchCrisisActivity("CRISIS"); return true; }
            if (id == R.id.nav_dashboard) return true;
            return false;
        });
    }

    /**
     * Lanza CrisisActivity pasando el tipo de solicitud.
     * @param requestType "CRISIS" | "DISTRACTION" | "FAMILY_MOTIVATION"
     */
    private void launchCrisisActivity(String requestType) {
        Intent intent = new Intent(this, CrisisActivity.class);
        intent.putExtra(CrisisActivity.EXTRA_ADDICTION,    currentAddiction);
        intent.putExtra(CrisisActivity.EXTRA_STREAK,       currentStreak);
        intent.putExtra(CrisisActivity.EXTRA_MOOD_EMOJI,   currentMoodEmoji);
        intent.putExtra(CrisisActivity.EXTRA_MOOD_LABEL,   currentMoodLabel);
        intent.putExtra(CrisisActivity.EXTRA_REQUEST_TYPE, requestType);
        startActivity(intent);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    private int getSelectedBlockHours() {
        if (binding.chip30min.isChecked())  return 1;
        if (binding.chip1h.isChecked())     return 1;
        if (binding.chip3h.isChecked())     return 3;
        if (binding.chipNight.isChecked()) {
            Calendar midnight = Calendar.getInstance();
            midnight.set(Calendar.HOUR_OF_DAY, 23);
            midnight.set(Calendar.MINUTE, 59);
            return (int) TimeUnit.MILLISECONDS.toHours(
                    midnight.getTimeInMillis() - System.currentTimeMillis()) + 1;
        }
        return 0;
    }

    private String getMotivationalMessage(int streak) {
        if (streak == 0)  return "¡Hoy es un gran día para comenzar!";
        if (streak == 1)  return "¡Primer día completado! El más difícil ya pasó.";
        if (streak < 7)   return "¡Vas " + streak + " días! Sigue construyendo.";
        if (streak < 14)  return "¡Una semana! Estás creando un nuevo hábito.";
        if (streak < 30)  return "¡Increíble! " + streak + " días de fortaleza.";
        if (streak < 90)  return "¡Un mes! Tu cerebro está cambiando. 🧠";
        return "¡Eres una inspiración! " + streak + " días sin recaída. 🏆";
    }

    private long getMidnightTimestamp() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE,      0);
        cal.set(Calendar.SECOND,      0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

    private void showSnackbar(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
    }
}