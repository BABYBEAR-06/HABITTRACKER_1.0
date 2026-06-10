package com.PUCE.habittracker.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.PUCE.habittracker.databinding.ActivityOnboardingBinding;
import com.PUCE.habittracker.ui.dashboard.DashboardActivity;

/**
 * OnboardingActivity — versión actualizada.
 *
 * FLUJO CON EL NUEVO STEP 1b:
 *
 *   Paso 1  → OnboardingStep1Fragment  (selección de adicción, 4 opciones)
 *     ↓ si eligió "digital"
 *   Paso 1b → OnboardingStep1bFragment (permisos de sistema: UsageStats + Accessibility)
 *     ↓ siempre (con o sin permisos)
 *   Paso 2  → OnboardingStep2Fragment  (motivación personal — sin cambios)
 *     ↓
 *   Paso 3  → OnboardingStep3Fragment  (meta en días — sin cambios)
 *     ↓
 *   DashboardActivity
 *
 * CAMBIOS RESPECTO A LA VERSIÓN ANTERIOR:
 *   - Se agrega step1bFragment y la lógica condicional en handleNext().
 *   - La barra de progreso ahora calcula el total correcto (3 o 4 pasos).
 *   - onPermissionsSkipped() permite a Step1bFragment comunicar que el
 *     usuario omitió los permisos y debe avanzar al paso 2.
 *   - El ViewModel guarda si el usuario tiene bloqueo digital activo.
 *   - TODO LO DEMÁS permanece igual (animaciones, Snackbar de error, etc.).
 */
public class OnboardingActivity extends AppCompatActivity {

    private ActivityOnboardingBinding binding;
    private OnboardingViewModel viewModel;

    // Fragments (mismos de antes + el nuevo 1b)
    private OnboardingStep1Fragment  step1Fragment;
    private OnboardingStep1bFragment step1bFragment;
    private OnboardingStep2Fragment  step2Fragment;
    private OnboardingStep3Fragment  step3Fragment;

    // Paso actual en la secuencia lógica
    // Valores: 1 → 1b (solo si digital) → 2 → 3
    private static final int STEP_1    = 1;
    private static final int STEP_1B   = 10;  // "10" para no colisionar con los pasos 1,2,3
    private static final int STEP_2    = 2;
    private static final int STEP_3    = 3;

    private int currentStep = STEP_1;
    private boolean hasDigitalAddiction = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(OnboardingViewModel.class);

        // Instanciar todos los fragments
        step1Fragment  = new OnboardingStep1Fragment();
        step1bFragment = new OnboardingStep1bFragment();
        step2Fragment  = new OnboardingStep2Fragment();
        step3Fragment  = new OnboardingStep3Fragment();

        showStep(STEP_1);

        binding.btnNext.setOnClickListener(v -> handleNext());
        binding.btnBack.setOnClickListener(v -> handleBack());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // NAVEGACIÓN ENTRE PASOS
    // ─────────────────────────────────────────────────────────────────────────

    private void handleNext() {
        switch (currentStep) {

            case STEP_1:
                // Validar selección
                if (!step1Fragment.hasSelection()) {
                    showError("Selecciona al menos un hábito");
                    return;
                }
                // Guardar en ViewModel
                viewModel.setSelectedAddictions(step1Fragment.getSelectedAddictions());
                hasDigitalAddiction = step1Fragment.isDigitalSelected();
                viewModel.setHasDigitalAddiction(hasDigitalAddiction);

                // Si eligió Digital → mostrar paso de permisos
                if (hasDigitalAddiction) {
                    showStep(STEP_1B);
                } else {
                    showStep(STEP_2);
                }
                break;

            case STEP_1B:
                // El usuario puede continuar con o sin permisos (son opcionales)
                // Solo guardamos si los permisos están activos para habilitar el módulo
                viewModel.setBlockingEnabled(step1bFragment.areAllPermissionsGranted());
                showStep(STEP_2);
                break;

            case STEP_2:
                viewModel.setMotivation(step2Fragment.getMotivation());
                showStep(STEP_3);
                break;

            case STEP_3:
                viewModel.setGoalDays(step3Fragment.getGoalDays());
                viewModel.saveOnboardingData();
                goToDashboard();
                break;
        }
    }

    private void handleBack() {
        switch (currentStep) {
            case STEP_1B: showStep(STEP_1);  break;
            case STEP_2:
                if (hasDigitalAddiction) showStep(STEP_1B);
                else showStep(STEP_1);
                break;
            case STEP_3:  showStep(STEP_2);  break;
            default:      /* STEP_1: no hay atrás */ break;
        }
    }

    /**
     * Llamado desde OnboardingStep1bFragment cuando el usuario
     * pulsa "Omitir por ahora". Avanza directamente al paso 2.
     */
    public void onPermissionsSkipped() {
        viewModel.setBlockingEnabled(false);
        showStep(STEP_2);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // MOSTRAR UN PASO
    // ─────────────────────────────────────────────────────────────────────────

    private void showStep(int step) {
        currentStep = step;

        // Seleccionar el fragment correspondiente
        Fragment fragment;
        switch (step) {
            case STEP_1B: fragment = step1bFragment; break;
            case STEP_2:  fragment = step2Fragment;  break;
            case STEP_3:  fragment = step3Fragment;  break;
            default:      fragment = step1Fragment;  break;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(
                        android.R.anim.slide_in_left,
                        android.R.anim.slide_out_right)
                .replace(binding.onboardingContainer.getId(), fragment)
                .commit();

        // ── Actualizar barra de progreso ──────────────────────────────────
        // Total de pasos: 4 si digital, 3 si no
        int totalSteps = hasDigitalAddiction ? 4 : 3;
        int visualStep = getVisualStep(step, hasDigitalAddiction);
        int progress = (visualStep * 100) / totalSteps;

        binding.onboardingProgress.setProgressCompat(progress, true);
        binding.tvStepCounter.setText(visualStep + " / " + totalSteps);

        // ── Botón atrás: ocultar en el primer paso ────────────────────────
        binding.btnBack.setVisibility(step == STEP_1 ? View.GONE : View.VISIBLE);

        // ── Texto del botón siguiente ─────────────────────────────────────
        binding.btnNext.setText(step == STEP_3 ? "¡Empecemos!" : "Continuar");
    }

    /**
     * Convierte el identificador de paso interno (1, 10, 2, 3)
     * al número visual que se muestra al usuario (1, 2, 3 o 1, 2, 3, 4).
     */
    private int getVisualStep(int step, boolean hasDigital) {
        switch (step) {
            case STEP_1:  return 1;
            case STEP_1B: return 2;
            case STEP_2:  return hasDigital ? 3 : 2;
            case STEP_3:  return hasDigital ? 4 : 3;
            default:      return 1;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // NAVEGACIÓN FINAL
    // ─────────────────────────────────────────────────────────────────────────

    private void goToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showError(String msg) {
        com.google.android.material.snackbar.Snackbar
                .make(binding.getRoot(), msg,
                        com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                .setBackgroundTint(getColor(com.PUCE.habittracker.R.color.error_color))
                .setTextColor(getColor(android.R.color.white))
                .show();
    }
}