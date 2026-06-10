package com.PUCE.habittracker.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Entidad SQL: tabla "streaks"
 *
 * ESQUEMA v3:
 *   streaks(id, user_id FK, addiction_key, current_streak,
 *           best_streak, goal_days, start_date,
 *           last_relapse_date, updated_at)
 *   UNIQUE (user_id, addiction_key)
 *
 * CAMPO NUEVO start_date:
 *   Guarda "yyyy-MM-dd" del día en que el usuario inició el seguimiento.
 *   Permite que el calendario de StatsActivity solo pinte días verdes
 *   a partir de esa fecha — evita marcar meses anteriores como cumplidos
 *   cuando la cuenta es nueva.
 */
@Entity(
        tableName   = "streaks",
        foreignKeys = @ForeignKey(
                entity        = User.class,
                parentColumns = "id",
                childColumns  = "user_id",
                onDelete      = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"user_id", "addiction_key"}, unique = true),
                @Index("user_id")
        }
)
public class Streak {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public int id;

    @ColumnInfo(name = "user_id")
    public int userId;

    @ColumnInfo(name = "addiction_key")
    public String addictionKey;

    @ColumnInfo(name = "current_streak")
    public int currentStreak = 0;

    @ColumnInfo(name = "best_streak")
    public int bestStreak = 0;

    @ColumnInfo(name = "goal_days")
    public int goalDays = 30;

    /**
     * Fecha en que el usuario comenzó a monitorear este hábito.
     * Formato: "yyyy-MM-dd". Se asigna una sola vez en initStreak()
     * y nunca se modifica — ni en recaídas ni en resets.
     */
    @ColumnInfo(name = "start_date")
    public String startDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(new Date());

    @ColumnInfo(name = "last_relapse_date")
    public String lastRelapseDate;

    @ColumnInfo(name = "updated_at")
    public long updatedAt = System.currentTimeMillis();
}