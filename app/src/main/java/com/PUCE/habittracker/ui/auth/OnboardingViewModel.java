package com.PUCE.habittracker.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.UserAddiction;
import com.PUCE.habittracker.data.repository.AuthRepository;
import com.PUCE.habittracker.data.repository.StreakRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OnboardingViewModel — sin Firebase.
 *
 * Mantiene la misma interfaz pública que OnboardingActivity espera:
 *   setSelectedAddictions(), setMotivation(), setGoalDays(),
 *   setHasDigitalAddiction(), setBlockingEnabled(), saveOnboardingData()
 *
 * saveOnboardingData() escribe en Room (user_addictions + streaks)
 * en lugar de Firestore.
 */
public class OnboardingViewModel extends AndroidViewModel {

    private List<String> selectedAddictions;
    private String  motivation           = "";
    private int     goalDays             = 30;
    private boolean hasDigitalAddiction  = false;
    private boolean blockingEnabled      = false;

    private final AuthRepository   authRepository;
    private final StreakRepository streakRepository;
    private final AppDatabase      db;
    private final ExecutorService  executor = Executors.newSingleThreadExecutor();

    public final MutableLiveData<Boolean> onboardingComplete = new MutableLiveData<>();
    public final MutableLiveData<String>  errorMessage       = new MutableLiveData<>();

    public OnboardingViewModel(@NonNull Application application) {
        super(application);
        authRepository   = new AuthRepository(application);
        streakRepository = new StreakRepository(application);
        db               = AppDatabase.getInstance(application);
    }

    // ── Setters (misma interfaz que OnboardingActivity usa) ───────────────────

    public void setSelectedAddictions(List<String> addictions) {
        this.selectedAddictions  = addictions;
        this.hasDigitalAddiction = addictions != null && addictions.contains("digital");
    }

    public void setMotivation(String motivation) {
        this.motivation = motivation;
    }

    public void setGoalDays(int days) {
        this.goalDays = days;
    }

    /** Llamado desde OnboardingActivity cuando el usuario elige Digital en Step 1. */
    public void setHasDigitalAddiction(boolean hasDigital) {
        this.hasDigitalAddiction = hasDigital;
    }

    /** Llamado desde OnboardingActivity tras el Step 1b (permisos de sistema). */
    public void setBlockingEnabled(boolean enabled) {
        this.blockingEnabled = enabled;
    }

    // ── Guardar datos del onboarding en Room ──────────────────────────────────

    /**
     * Inserta una UserAddiction por cada adicción seleccionada
     * e inicializa su racha en la tabla streaks.
     *
     * Usa el userId de la sesión activa guardado por AuthRepository
     * en SharedPreferences (el usuario ya se registró antes del onboarding).
     */
    public void saveOnboardingData() {
        int userId = authRepository.getLoggedUserId();
        if (userId == -1) {
            errorMessage.postValue("No hay sesión activa.");
            return;
        }
        if (selectedAddictions == null || selectedAddictions.isEmpty()) {
            errorMessage.postValue("Selecciona al menos una adicción.");
            return;
        }

        executor.execute(() -> {
            try {
                for (String addictionKey : selectedAddictions) {
                    // PK compuesta (user_id, addiction_key) evita duplicados
                    UserAddiction ua = new UserAddiction();
                    ua.userId       = userId;
                    ua.addictionKey = addictionKey;
                    ua.createdAt    = System.currentTimeMillis();
                    db.userDao().insertAddiction(ua);

                    // Racha inicial vacía para cada adicción
                    streakRepository.initStreak(userId, addictionKey, goalDays);
                }

                // Actualizar goalDays en el perfil del usuario
                com.PUCE.habittracker.data.entities.User user =
                        db.userDao().getUserByIdSync(userId);
                if (user != null) {
                    user.goalDays = goalDays;
                    db.userDao().updateUser(user);
                }

                onboardingComplete.postValue(true);

            } catch (Exception e) {
                errorMessage.postValue("Error al guardar: " + e.getMessage());
            }
        });
    }
}