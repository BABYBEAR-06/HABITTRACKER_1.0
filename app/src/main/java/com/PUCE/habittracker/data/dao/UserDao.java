package com.PUCE.habittracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.PUCE.habittracker.data.entities.User;
import com.PUCE.habittracker.data.entities.UserAddiction;
import java.util.List;

/**
 * DAO de usuarios y autenticación.
 *
 * DEFENSA ACADÉMICA:
 *   Room genera el SQL en tiempo de compilación, no en runtime.
 *   Si una query está mal escrita, falla al compilar, no al ejecutar.
 *   Esto elimina una clase entera de bugs en producción.
 */
@Dao
public interface UserDao {

    // ── Registro e inicio de sesión ───────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insertUser(User user);

    /**
     * Busca usuario por email para verificar contraseña en login.
     * Devuelve null si el email no existe.
     */
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    LiveData<User> getUserById(int userId);

    @Update
    void updateUser(User user);

    @Query("DELETE FROM users WHERE id = :userId")
    void deleteUser(int userId);

    // ── Adicciones del usuario ────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAddiction(UserAddiction addiction);

    /**
     * Lista las claves de adicciones activas del usuario.
     * LiveData: la UI se actualiza automáticamente al agregar/quitar adicciones.
     */
    @Query("SELECT addiction_key FROM user_addictions WHERE user_id = :userId ORDER BY created_at ASC")
    LiveData<List<String>> getUserAddictions(int userId);

    @Query("SELECT addiction_key FROM user_addictions WHERE user_id = :userId ORDER BY created_at ASC")
    List<String> getUserAddictionsSync(int userId);

    @Query("DELETE FROM user_addictions WHERE user_id = :userId AND addiction_key = :key")
    void removeAddiction(int userId, String key);
    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    User getUserByIdSync(int userId);
}