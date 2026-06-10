package com.PUCE.habittracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.PUCE.habittracker.data.entities.DailyLog;
import java.util.List;

/**
 * DAO de registros diarios.
 * Alimenta el calendario de StatsActivity y las estadísticas semanales.
 */
@Dao
public interface DailyLogDao {

    /**
     * UPSERT: si ya existe log para (user_id, addiction_key, date),
     * lo reemplaza. Implementado con REPLACE sobre el índice UNIQUE.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertLog(DailyLog log);

    @Query("SELECT * FROM daily_logs WHERE user_id = :userId AND addiction_key = :key ORDER BY date DESC LIMIT 30")
    LiveData<List<DailyLog>> getLast30Days(int userId, String key);

    /**
     * % de días sin recaída en el mes actual.
     * CAST a REAL para división con decimales en SQLite.
     */
    @Query("""
        SELECT
            CAST(SUM(CASE WHEN had_relapse = 0 THEN 1 ELSE 0 END) AS REAL)
            / COUNT(*) * 100
        FROM daily_logs
        WHERE user_id    = :userId
          AND addiction_key = :key
          AND date LIKE :yearMonth || '%'
    """)
    LiveData<Float> getNoRelapsePercentForMonth(int userId, String key, String yearMonth);

    /**
     * Episodios de alimentación hoy.
     * Devuelve 0 si no existe registro (COALESCE).
     */
    @Query("""
        SELECT COALESCE(episodes, 0)
        FROM daily_logs
        WHERE user_id = :userId AND addiction_key = 'alimentacion' AND date = :date
        LIMIT 1
    """)
    LiveData<Integer> getEpisodesToday(int userId, String date);

    @Query("SELECT * FROM daily_logs WHERE user_id = :userId AND addiction_key = :key AND date = :date LIMIT 1")
    DailyLog getLogSync(int userId, String key, String date);
}