package com.PUCE.habittracker.data.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.PUCE.habittracker.data.dao.*;
import com.PUCE.habittracker.data.entities.*;

/**
 * AppDatabase — Punto de entrada único a la base de datos Room/SQLite.
 *
 * PATRÓN SINGLETON:
 *   Una sola instancia por proceso. Room no es thread-safe para creación,
 *   por eso se usa synchronized + double-checked locking.
 *
 * DEFENSA ACADÉMICA:
 *   - version = 3: se incrementó por dos cambios de esquema:
 *       v2 → añadido crisis_sessions
 *       v3 → añadido start_date en streaks para tracking correcto de inicio
 *   - fallbackToDestructiveMigration(): en desarrollo, si hay cambio de
 *     esquema sin Migration, Room borra y recrea en lugar de crashear.
 *   - exportSchema = false: simplifica el proyecto académico.
 *
 * TABLAS:
 *   users              → credenciales y perfil
 *   user_addictions    → adicciones activas del usuario
 *   streaks            → racha actual, mejor racha y fecha de inicio
 *   relapses           → log histórico de recaídas
 *   daily_logs         → registro diario (estado de ánimo, episodios)
 *   crisis_sessions    → auditoría de uso del modo crisis
 */
@Database(
        entities = {
                User.class,
                UserAddiction.class,
                Streak.class,
                Relapse.class,
                DailyLog.class,
                CrisisSession.class
        },
        version      = 3,       // ← subido de 2 a 3 por el nuevo campo start_date
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;
    private static final String DB_NAME = "habitguard.db";

    // ── DAOs abstractos (Room los implementa en tiempo de compilación) ────────
    public abstract UserDao          userDao();
    public abstract StreakDao         streakDao();
    public abstract RelapseDao        relapseDao();
    public abstract DailyLogDao       dailyLogDao();
    public abstract CrisisSessionDao  crisisSessionDao();

    // ── Singleton thread-safe ─────────────────────────────────────────────────
    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DB_NAME
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}