// ui/crisis/CrisisViewModel.java
package com.PUCE.habittracker.ui.crisis;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.PUCE.habittracker.data.model.AIRecommendation;
import com.PUCE.habittracker.data.model.AIRequestType;
import com.PUCE.habittracker.data.model.CrisisContext;
import com.PUCE.habittracker.data.repository.AIRepository;

/**
 * CrisisViewModel — lógica de la pantalla de crisis.
 *
 * Expone tres acciones al Fragment:
 *   requestCrisisSupport()      → prompt de crisis (terapeuta)
 *   requestDistraction()        → prompt de distracción (actividad rápida)
 *   requestFamilyMotivation()   → prompt de motivación familiar
 *
 * Usa withRequestType() para clonar el contexto base con el tipo correcto
 * sin modificar el objeto original.
 */
public class CrisisViewModel extends AndroidViewModel {

    // ── LiveData públicos ─────────────────────────────────────────
    public final MutableLiveData<AIRecommendation> recommendation = new MutableLiveData<>();
    public final MutableLiveData<Boolean>          isLoading      = new MutableLiveData<>(false);
    public final MutableLiveData<String>           errorMessage   = new MutableLiveData<>();

    // ── Dependencias ──────────────────────────────────────────────
    private final AIRepository aiRepository;

    /** Contexto base del usuario — se setea desde el Fragment antes de llamar cualquier acción. */
    private CrisisContext baseContext;

    // ── Constructor ───────────────────────────────────────────────

    public CrisisViewModel(@NonNull Application application) {
        super(application);
        aiRepository = AIRepository.getInstance();
    }

    // ── API pública ───────────────────────────────────────────────

    /**
     * Establece el contexto base del usuario.
     * Debe llamarse desde el Fragment antes de cualquier request,
     * normalmente en onViewCreated() con los datos del usuario.
     *
     * @param context Contexto construido con CrisisContext.Builder
     */
    public void setContext(CrisisContext context) {
        this.baseContext = context;
    }

    /** Solicita apoyo emocional de crisis (botón "Estoy en crisis"). */
    public void requestCrisisSupport() {
        requestRecommendation(baseContext.withRequestType(AIRequestType.CRISIS));
    }

    /** Solicita una actividad de distracción (botón "Necesito distracción"). */
    public void requestDistraction() {
        requestRecommendation(baseContext.withRequestType(AIRequestType.DISTRACTION));
    }

    /** Solicita motivación familiar (botón "Mensaje de mi familia"). */
    public void requestFamilyMotivation() {
        requestRecommendation(baseContext.withRequestType(AIRequestType.FAMILY_MOTIVATION));
    }

    /** Limpia el error después de mostrarlo en el Fragment. */
    public void clearError() {
        errorMessage.setValue(null);
    }

    // ── Lógica interna ────────────────────────────────────────────

    private void requestRecommendation(CrisisContext context) {
        if (context == null) {
            errorMessage.setValue("Contexto no inicializado. Vuelve al dashboard.");
            return;
        }

        isLoading.setValue(true);

        aiRepository.getRecommendation(context, new AIRepository.AICallback<AIRecommendation>() {
            @Override
            public void onSuccess(AIRecommendation result) {
                recommendation.postValue(result);
                isLoading.postValue(false);
            }

            @Override
            public void onError(String error) {
                errorMessage.postValue(error);
                isLoading.postValue(false);
            }
        });
    }
}