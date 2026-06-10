package com.PUCE.habittracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.PUCE.habittracker.data.entities.Relapse;
import java.util.List;

/**
 * DAO de recaídas.
 * Queries SQL diseñadas para alimentar los gráficos de StatsActivity.
 */
@Dao
public interface RelapseDao {

    @Insert
    long insertRelapse(Relapse relapse);

    @Query("SELECT * FROM relapses WHERE user_id = :userId AND addiction_key = :key ORDER BY timestamp DESC")
    LiveData<List<Relapse>> getRelapses(int userId, String key);

    /**
     * Cuenta recaídas por mes para el gráfico de barras.
     * strftime('%Y-%m', date / 1000, 'unixepoch') agrupa por año-mes.
     * Ejemplo resultado: [{"month":"2025-01","count":3}, ...]
     */
    @Query("""
        SELECT strftime('%Y-%m', date) AS month, COUNT(*) AS count
        FROM relapses
        WHERE user_id = :userId AND addiction_key = :key
        GROUP BY month
        ORDER BY month ASC
        LIMIT 6
    """)
    LiveData<List<MonthlyCount>> getMonthlyRelapseCount(int userId, String key);

    /**
     * POJO para el resultado de la query agregada.
     * Room mapea automáticamente las columnas al POJO por nombre.
     */
    class MonthlyCount {
        public String month;
        public int    count;
    }

    /**
     * Racha promedio en el momento de las recaídas.
     * Útil para defender: "los usuarios recaen con mayor frecuencia
     * antes de los 7 días de racha".
     */
    @Query("""
        SELECT AVG(streak_at_relapse)
        FROM relapses
        WHERE user_id = :userId AND addiction_key = :key
    """)
    LiveData<Float> getAverageStreakAtRelapse(int userId, String key);

    @Query("SELECT COUNT(*) FROM relapses WHERE user_id = :userId AND date = :date")
    int countRelapsesOnDate(int userId, String date);
}