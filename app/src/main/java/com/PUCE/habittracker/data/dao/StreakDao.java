package com.PUCE.habittracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.PUCE.habittracker.data.entities.Streak;

/**
 * DAO de rachas por adicción.
 *
 * PATRÓN UPSERT:
 *   Room no tiene @Upsert en versiones anteriores a 2.5.
 *   Se implementa con @Insert(REPLACE) sobre la constraint UNIQUE(user_id, addiction_key).
 *   SQLite hace DELETE + INSERT automáticamente al violar el UNIQUE.
 */
@Dao
public interface StreakDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertStreak(Streak streak);

    /**
     * Query parametrizada: Room usa PreparedStatement internamente.
     * Inmune a SQL injection por diseño.
     */
    @Query("SELECT * FROM streaks WHERE user_id = :userId AND addiction_key = :key LIMIT 1")
    LiveData<Streak> getStreak(int userId, String key);

    @Query("SELECT * FROM streaks WHERE user_id = :userId AND addiction_key = :key LIMIT 1")
    Streak getStreakSync(int userId, String key);

    /**
     * Reinicia la racha a 0 conservando best_streak.
     * UPDATE parcial: solo toca current_streak y last_relapse_date.
     * best_streak se actualiza solo si current_streak lo supera (ver StreakRepository).
     */
    @Query("""
        UPDATE streaks
        SET current_streak    = 0,
            last_relapse_date = :date,
            updated_at        = :now
        WHERE user_id = :userId AND addiction_key = :key
    """)
    void resetStreak(int userId, String key, String date, long now);

    /**
     * Incrementa la racha en 1 y actualiza best_streak si corresponde.
     * MAX(best_streak, current_streak + 1) garantiza que best_streak
     * nunca decrece, incluso si se llama múltiples veces el mismo día.
     */
    @Query("""
        UPDATE streaks
        SET current_streak = current_streak + 1,
            best_streak    = MAX(best_streak, current_streak + 1),
            updated_at     = :now
        WHERE user_id = :userId AND addiction_key = :key
    """)
    void incrementStreak(int userId, String key, long now);
}