package com.PUCE.habittracker.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Entidad SQL: tabla "daily_logs"
 *
 * ESQUEMA:
 *   daily_logs(id, user_id FK→users CASCADE,
 *              addiction_key, date, had_relapse,
 *              mood_label, episodes, timestamp)
 *   UNIQUE (user_id, addiction_key, date)
 *
 * DEFENSA ACADÉMICA:
 *   - UNIQUE de 3 columnas: exactamente un log por usuario + hábito + día.
 *   - had_relapse INTEGER (0/1): SUM(had_relapse) da recaídas en un período.
 *   - episodes: AVG(episodes) GROUP BY strftime('%W', date) → tendencia semanal.
 *   - Usado por StatsActivity para construir los gráficos de MPAndroidChart.
 */
@Entity(
        tableName   = "daily_logs",
        foreignKeys = @ForeignKey(
                entity        = User.class,
                parentColumns = "id",
                childColumns  = "user_id",
                onDelete      = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"user_id", "addiction_key", "date"}, unique = true),
                @Index("user_id")
        }
)
public class DailyLog {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public int id;

    @ColumnInfo(name = "user_id")
    public int userId;

    @ColumnInfo(name = "addiction_key")
    public String addictionKey;

    @ColumnInfo(name = "date")
    public String date;

    @ColumnInfo(name = "had_relapse")
    public boolean hadRelapse = false;

    @ColumnInfo(name = "mood_label")
    public String moodLabel;

    @ColumnInfo(name = "episodes")
    public int episodes = 0;

    @ColumnInfo(name = "timestamp")
    public long timestamp = System.currentTimeMillis();
}