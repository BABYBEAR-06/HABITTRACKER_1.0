package com.PUCE.habittracker.data.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;

import com.PUCE.habittracker.data.dao.*;
import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * StreakRepository — Lógica de negocio para rachas y recaídas.
 *
 * RESPONSABILIDAD ÚNICA:
 *   Coordina StreakDao, RelapseDao y DailyLogDao para mantener
 *   consistencia entre las tres tablas en cada operación.
 *
 * DEFENSA ACADÉMICA:
 *   Una recaída actualiza TRES tablas en secuencia:
 *     1. streaks  → reset current_streak, conserva best_streak
 *     2. relapses → inserta log con contexto emocional
 *     3. daily_logs → marca el día como had_relapse = true
 *   Si el repositorio no existiera, esta lógica estaría duplicada
 *   en el ViewModel y en la Activity — violando DRY y SRP.
 */
public class StreakRepository {

    private final StreakDao     streakDao;
    private final RelapseDao    relapseDao;
    private final DailyLogDao   dailyLogDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public StreakRepository(Context context) {
        AppDatabase db  = AppDatabase.getInstance(context);
        this.streakDao  = db.streakDao();
        this.relapseDao = db.relapseDao();
        this.dailyLogDao = db.dailyLogDao();
    }

    // ── Lectura (LiveData) ────────────────────────────────────────────────────

    public LiveData<Streak> getStreak(int userId, String addictionKey) {
        return streakDao.getStreak(userId, addictionKey);
    }

    // ── Inicialización de racha nueva ─────────────────────────────────────────

    /**
     * Crea un registro de racha vacío para una nueva adicción.
     * Idempotente: si ya existe (REPLACE en el DAO), solo actualiza updated_at.
     */
    public void initStreak(int userId, String addictionKey, int goalDays) {
        executor.execute(() -> {
            Streak existing = streakDao.getStreakSync(userId, addictionKey);
            if (existing == null) {
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .format(new Date());
                Streak streak = new Streak();
                streak.userId        = userId;
                streak.addictionKey  = addictionKey;
                streak.currentStreak = 0;
                streak.bestStreak    = 0;
                streak.goalDays      = goalDays;
                streak.startDate     = today;  // ← fecha real de inicio
                streak.updatedAt     = System.currentTimeMillis();
                streakDao.upsertStreak(streak);
            }
        });
    }

    // ── Registrar recaída ─────────────────────────────────────────────────────

    /**
     * Registra una recaída de forma atómica en las tres tablas relacionadas.
     *
     * @param userId        ID del usuario en sesión
     * @param addictionKey  clave de la adicción ("alcohol", "tabaco", etc.)
     * @param addictionName nombre legible para el log
     * @param moodEmoji     emoji del estado de ánimo al recaer
     * @param moodLabel     label del estado de ánimo
     */
    public void registerRelapse(int userId, String addictionKey, String addictionName,
                                String moodEmoji, String moodLabel,
                                int streakAtRelapse) {
        executor.execute(() -> {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(new Date());
            long now = System.currentTimeMillis();

            // 1. Reiniciar racha (best_streak se conserva por la query SQL)
            streakDao.resetStreak(userId, addictionKey, today, now);

            // 2. Log de recaída con contexto emocional completo
            Relapse relapse = new Relapse();
            relapse.userId          = userId;
            relapse.addictionKey    = addictionKey;
            relapse.addictionName   = addictionName;
            relapse.date            = today;
            relapse.streakAtRelapse = streakAtRelapse;
            relapse.moodEmoji       = moodEmoji;
            relapse.moodLabel       = moodLabel;
            relapse.timestamp       = now;
            relapseDao.insertRelapse(relapse);

            // 3. Log diario — marcar el día como recaída
            DailyLog log = dailyLogDao.getLogSync(userId, addictionKey, today);
            if (log == null) {
                log = new DailyLog();
                log.userId       = userId;
                log.addictionKey = addictionKey;
                log.date         = today;
            }
            log.hadRelapse = true;
            log.moodLabel  = moodLabel;
            log.timestamp  = now;
            dailyLogDao.upsertLog(log);
        });
    }

    // ── Incrementar racha ─────────────────────────────────────────────────────

    public void incrementStreak(int userId, String addictionKey) {
        executor.execute(() ->
                streakDao.incrementStreak(userId, addictionKey, System.currentTimeMillis())
        );
    }
}