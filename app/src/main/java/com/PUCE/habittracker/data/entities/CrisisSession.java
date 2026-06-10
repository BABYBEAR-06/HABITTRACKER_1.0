package com.PUCE.habittracker.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Entidad SQL: tabla "crisis_sessions"
 *
 * Auditoría de uso del modo crisis. Permite analizar:
 *   - ¿Qué adicción genera más crisis? → GROUP BY addiction_key
 *   - ¿Qué ánimo precede a las crisis? → GROUP BY mood_label
 *   - ¿El usuario completa los ejercicios? → WHERE action = 'breathing_completed'
 */
@Entity(
        tableName   = "crisis_sessions",
        foreignKeys = @ForeignKey(
                entity        = User.class,
                parentColumns = "id",
                childColumns  = "user_id",
                onDelete      = ForeignKey.CASCADE
        ),
        indices = { @Index("user_id") }
)
public class CrisisSession {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public int id;

    @ColumnInfo(name = "user_id")
    public int userId;

    @ColumnInfo(name = "addiction_key")
    public String addictionKey;

    @ColumnInfo(name = "streak")
    public int streak;

    @ColumnInfo(name = "mood_label")
    public String moodLabel;

    /** "distraction_done" | "breathing_completed" | "feel_better" */
    @ColumnInfo(name = "action")
    public String action;

    @ColumnInfo(name = "timestamp")
    public long timestamp = System.currentTimeMillis();
}