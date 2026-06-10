package com.PUCE.habittracker.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Entidad SQL: tabla "relapses"
 *
 * ESQUEMA:
 *   relapses(id, user_id FK→users CASCADE,
 *            addiction_key, addiction_name, date,
 *            streak_at_relapse, mood_emoji, mood_label, timestamp)
 *
 * DEFENSA ACADÉMICA:
 *   - streak_at_relapse: "¿en qué momento del progreso se recae más?"
 *     Permite query: SELECT AVG(streak_at_relapse) GROUP BY addiction_key
 *   - mood_label correlaciona estado emocional con recaídas para el análisis.
 *   - Índice en "date": acelera queries de calendario en StatsActivity.
 */
@Entity(
        tableName   = "relapses",
        foreignKeys = @ForeignKey(
                entity        = User.class,
                parentColumns = "id",
                childColumns  = "user_id",
                onDelete      = ForeignKey.CASCADE
        ),
        indices = { @Index("user_id"), @Index("date") }
)
public class Relapse {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public int id;

    @ColumnInfo(name = "user_id")
    public int userId;

    @ColumnInfo(name = "addiction_key")
    public String addictionKey;

    @ColumnInfo(name = "addiction_name")
    public String addictionName;

    /** "yyyy-MM-dd" — compatible con GROUP BY y JOIN por fecha */
    @ColumnInfo(name = "date")
    public String date;

    @ColumnInfo(name = "streak_at_relapse")
    public int streakAtRelapse;

    @ColumnInfo(name = "mood_emoji")
    public String moodEmoji;

    @ColumnInfo(name = "mood_label")
    public String moodLabel;

    @ColumnInfo(name = "timestamp")
    public long timestamp = System.currentTimeMillis();
}