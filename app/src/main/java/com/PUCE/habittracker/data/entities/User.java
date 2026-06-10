package com.PUCE.habittracker.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

/**
 * Entidad SQL: tabla "users"
 *
 * ESQUEMA:
 *   users(id INTEGER PK AUTOINCREMENT,
 *         email TEXT UNIQUE NOT NULL,
 *         password_hash TEXT NOT NULL,
 *         name TEXT,
 *         goal_days INTEGER DEFAULT 30,
 *         created_at INTEGER)
 *
 * DEFENSA ACADÉMICA:
 *   - email con índice UNIQUE: constraint a nivel de base de datos, no solo app.
 *   - password_hash: BCrypt con salt, nunca texto plano (ver AuthRepository).
 *   - created_at: Unix millis para ordenar y filtrar cronológicamente.
 */
@Entity(
        tableName = "users",
        indices   = { @Index(value = {"email"}, unique = true) }
)
public class User {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public int id;

    @NonNull
    @ColumnInfo(name = "email")
    public String email = "";

    @NonNull
    @ColumnInfo(name = "password_hash")
    public String passwordHash = "";

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "goal_days")
    public int goalDays = 30;

    @ColumnInfo(name = "created_at")
    public long createdAt = System.currentTimeMillis();
}