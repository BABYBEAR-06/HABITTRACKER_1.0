package com.PUCE.habittracker.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.PUCE.habittracker.data.repository.AuthRepository;

/**
 * AuthViewModel — gestiona registro, login y estado de autenticación.
 *
 * Extiende AndroidViewModel para acceder a Application (necesario para
 * crear AuthRepository que requiere Context).
 *
 * LIVEDATA EXPUESTOS:
 *   isLoading   → muestra/oculta ProgressBar en la Activity
 *   authSuccess → userId del usuario autenticado (login o registro OK)
 *   authError   → mensaje de error para mostrar en Snackbar
 */
public class AuthViewModel extends AndroidViewModel {

    private final AuthRepository authRepository;

    private final MutableLiveData<Boolean> isLoading   = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> authSuccess = new MutableLiveData<>();
    private final MutableLiveData<String>  authError   = new MutableLiveData<>();

    public MutableLiveData<Boolean> getIsLoading()   { return isLoading; }
    public MutableLiveData<Integer> getAuthSuccess() { return authSuccess; }
    public MutableLiveData<String>  getAuthError()   { return authError; }

    public AuthViewModel(@NonNull Application application) {
        super(application);
        authRepository = new AuthRepository(application);
    }

    /** Verifica si hay sesión activa. Llamado por LoginActivity al arrancar. */
    public boolean isLoggedIn() {
        return authRepository.isLoggedIn();
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    /**
     * Firma compatible con LoginActivity: loginWithEmail(authRepository, email, password).
     * El parámetro authRepository se ignora — usamos el interno del ViewModel.
     * Mantener esta firma evita cambiar LoginActivity.
     */
    public void loginWithEmail(AuthRepository ignored, String email, String password) {
        loginWithEmail(email, password);
    }

    /** Versión sin parámetro redundante (uso interno y futuro). */
    public void loginWithEmail(String email, String password) {
        isLoading.setValue(true);
        authRepository.login(email, password, new AuthRepository.AuthCallback() {
            @Override public void onSuccess(int userId) {
                isLoading.postValue(false);
                authSuccess.postValue(userId);
            }
            @Override public void onError(String message) {
                isLoading.postValue(false);
                authError.postValue(message);
            }
        });
    }

    // ── Registro ──────────────────────────────────────────────────────────────

    /**
     * Firma compatible con RegisterActivity si usa registerWithEmail(authRepository, ...).
     */
    public void registerWithEmail(AuthRepository ignored, String name,
                                  String email, String password) {
        register(name, email, password);
    }

    public void register(String name, String email, String password) {
        isLoading.setValue(true);
        authRepository.register(name, email, password, new AuthRepository.AuthCallback() {
            @Override public void onSuccess(int userId) {
                isLoading.postValue(false);
                authSuccess.postValue(userId);
            }
            @Override public void onError(String message) {
                isLoading.postValue(false);
                authError.postValue(message);
            }
        });
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    public void logout() {
        authRepository.logout();
    }
}