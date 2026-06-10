package com.PUCE.habittracker.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import com.PUCE.habittracker.data.dao.UserDao;
import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AuthRepository — Registro, login y gestión de sesión local.
 *
 * SEGURIDAD:
 *   Contraseña hasheada con SHA-256 + salt aleatorio (SecureRandom).
 *   Formato almacenado: "salt:hash" donde ambos están en Base64.
 *
 *   NOTA ACADÉMICA: Para producción real se usaría BCrypt (más lento y resistente
 *   a ataques de diccionario). SHA-256+salt es suficiente para un proyecto académico
 *   y no requiere dependencias externas.
 *
 * SESIÓN:
 *   SharedPreferences guarda el userId del usuario logueado.
 *   Al hacer logout, se limpia. Al abrir la app, MainActivity lo verifica.
 *
 * THREADING:
 *   Room prohíbe queries en el hilo principal. Todas las operaciones de BD
 *   se ejecutan en un ExecutorService de hilo único (Executors.newSingleThreadExecutor).
 *   Los resultados se devuelven via callbacks a la Activity/ViewModel.
 */
public class AuthRepository {

    private static final String PREFS_NAME    = "habitguard_session";
    private static final String KEY_USER_ID   = "user_id";
    private static final int    NO_USER       = -1;

    private final UserDao         userDao;
    private final SharedPreferences prefs;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public AuthRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.userDao   = db.userDao();
        this.prefs     = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // ── Callbacks ─────────────────────────────────────────────────────────────

    public interface AuthCallback {
        void onSuccess(int userId);
        void onError(String message);
    }

    // ── Sesión activa ─────────────────────────────────────────────────────────

    /** Devuelve el userId guardado, o -1 si no hay sesión. */
    public int getLoggedUserId() {
        return prefs.getInt(KEY_USER_ID, NO_USER);
    }

    public boolean isLoggedIn() {
        return getLoggedUserId() != NO_USER;
    }

    private void saveSession(int userId) {
        prefs.edit().putInt(KEY_USER_ID, userId).apply();
    }

    public void logout() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }

    // ── Registro ──────────────────────────────────────────────────────────────

    /**
     * Registra un nuevo usuario en background.
     *
     * FLUJO:
     *   1. Generar salt aleatorio (SecureRandom, 16 bytes)
     *   2. Hash = SHA-256(salt + password)
     *   3. Guardar "salt:hash" en la BD
     *   4. Guardar userId en SharedPreferences (sesión automática)
     *   5. Notificar via callback en el mismo hilo de fondo
     *      (el ViewModel pasa el resultado al hilo principal con postValue)
     */
    public void register(String name, String email, String password, AuthCallback callback) {
        executor.execute(() -> {
            try {
                // Validar email único
                User existing = userDao.findByEmail(email.trim().toLowerCase());
                if (existing != null) {
                    callback.onError("Este email ya está registrado.");
                    return;
                }

                String hash = hashPassword(password);

                User user = new User();
                user.name         = name.trim();
                user.email        = email.trim().toLowerCase();
                user.passwordHash = hash;
                user.goalDays     = 30;
                user.createdAt    = System.currentTimeMillis();

                long newId = userDao.insertUser(user);
                saveSession((int) newId);
                callback.onSuccess((int) newId);

            } catch (Exception e) {
                callback.onError("Error al registrar: " + e.getMessage());
            }
        });
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    /**
     * Verifica credenciales y abre sesión si son correctas.
     *
     * FLUJO:
     *   1. Buscar usuario por email (índice UNIQUE → O(log n))
     *   2. Extraer salt del hash almacenado
     *   3. Recalcular hash con el salt y la contraseña ingresada
     *   4. Comparar hashes — si coinciden, sesión válida
     */
    public void login(String email, String password, AuthCallback callback) {
        executor.execute(() -> {
            try {
                User user = userDao.findByEmail(email.trim().toLowerCase());
                if (user == null) {
                    callback.onError("Email o contraseña incorrectos.");
                    return;
                }

                if (!verifyPassword(password, user.passwordHash)) {
                    callback.onError("Email o contraseña incorrectos.");
                    return;
                }

                saveSession(user.id);
                callback.onSuccess(user.id);

            } catch (Exception e) {
                callback.onError("Error al iniciar sesión: " + e.getMessage());
            }
        });
    }

    // ── Hash SHA-256 + salt ───────────────────────────────────────────────────

    /**
     * Genera hash seguro: salt:SHA-256(salt+password)
     * Ambos componentes en Base64 para almacenamiento en texto.
     */
    private String hashPassword(String password) throws NoSuchAlgorithmException {
        SecureRandom random = new SecureRandom();
        byte[] saltBytes = new byte[16];
        random.nextBytes(saltBytes);

        String salt = Base64.getEncoder().encodeToString(saltBytes);
        String hash = sha256(salt + password);

        return salt + ":" + hash;
    }

    private boolean verifyPassword(String password, String storedHash) {
        try {
            String[] parts = storedHash.split(":");
            if (parts.length != 2) return false;

            String salt = parts[0];
            String expectedHash = parts[1];
            String actualHash   = sha256(salt + password);

            return expectedHash.equals(actualHash);
        } catch (Exception e) {
            return false;
        }
    }

    private String sha256(String input) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hashBytes);
    }
}