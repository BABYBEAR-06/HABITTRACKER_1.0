package com.PUCE.habittracker.data.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Entidad SQL: tabla "user_addictions"
 *
 * RELACIÓN: Many-to-One con users.
 *
 * ESQUEMA:
 *   user_addictions(user_id INTEGER FK→users.id CASCADE DELETE,
 *                   addiction_key TEXT NOT NULL,
 *                   created_at INTEGER)
 *   PRIMARY KEY (user_id, addiction_key)
 *
 * REGLA DE ROOM PARA PKs COMPUESTAS:
 *   - Tipos primitivos (int, long): no necesitan @NonNull, nunca son null.
 *   - Tipos de referencia (String, objeto): OBLIGATORIO @NonNull.
 *     Sin él, Room lanza: "You must annotate primary keys with @NonNull"
 */
@Entity(
        tableName   = "user_addictions",
        primaryKeys = {"user_id", "addiction_key"},
        foreignKeys = @ForeignKey(
                entity        = User.class,
                parentColumns = "id",
                childColumns  = "user_id",
                onDelete      = ForeignKey.CASCADE
        ),
        indices = { @Index("user_id") }
)
public class UserAddiction {

    // int primitivo → Room no requiere @NonNull (no puede ser null por definición)
    @ColumnInfo(name = "user_id")
    public int userId;

    // String → @NonNull obligatorio porque Room lo necesita en PKs compuestas
    @NonNull
    @ColumnInfo(name = "addiction_key")
    public String addictionKey = "";

    @ColumnInfo(name = "created_at")
    public long createdAt = System.currentTimeMillis();
}