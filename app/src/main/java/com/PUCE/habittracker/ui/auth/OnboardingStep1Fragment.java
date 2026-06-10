package com.PUCE.habittracker.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.PUCE.habittracker.R;
import com.PUCE.habittracker.databinding.FragmentOnboardingStep1Binding;

import java.util.ArrayList;
import java.util.List;

/**
 * OnboardingStep1Fragment — Paso 1 del onboarding.
 *
 * CAMBIOS respecto a la versión anterior:
 *   - Grid reducido de 6 a 4 adicciones:
 *       alcohol, tabaco, digital, alimentacion
 *   - "Digital" agrupa: pantalla, redes sociales, compras y videojuegos.
 *   - Al seleccionar "digital" se muestra un banner informativo
 *     que avisa sobre los permisos de sistema del paso siguiente.
 *   - isDigitalSelected() permite a OnboardingActivity decidir
 *     si insertar el Step 1b (permisos) antes del Step 2.
 *
 * LO QUE NO CAMBIA:
 *   - Patrón de selección toggle (verde = seleccionado).
 *   - Métodos públicos hasSelection() y getSelectedAddictions().
 *   - ViewBinding y ciclo de vida del Fragment.
 */
public class OnboardingStep1Fragment extends Fragment {

    private FragmentOnboardingStep1Binding binding;

    // Lista de adicciones seleccionadas (puede ser más de una)
    private final List<String> selectedAddictions = new ArrayList<>();

    // Constantes de identificación de cada adicción
    public static final String ADDICTION_ALCOHOL       = "alcohol";
    public static final String ADDICTION_TABACO        = "tabaco";
    public static final String ADDICTION_DIGITAL       = "digital";
    public static final String ADDICTION_ALIMENTACION  = "alimentacion";

    public OnboardingStep1Fragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOnboardingStep1Binding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupCards();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CONFIGURACIÓN DE CARDS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Registra el listener de selección en cada una de las 4 cards.
     * La card "digital" tiene lógica extra para mostrar/ocultar el banner.
     */
    private void setupCards() {
        setupCard(binding.cardAlcohol,      ADDICTION_ALCOHOL,      false);
        setupCard(binding.cardTabaco,       ADDICTION_TABACO,       false);
        setupCard(binding.cardDigital,      ADDICTION_DIGITAL,      true);  // <- maneja banner
        setupCard(binding.cardAlimentacion, ADDICTION_ALIMENTACION, false);
    }

    /**
     * Configura el toggle de selección de una card.
     *
     * @param card          La MaterialCardView a configurar
     * @param addiction     Identificador de la adicción (constante ADDICTION_*)
     * @param managesBanner Si true, muestra/oculta bannerDigitalPermissions al toggelear
     */
    private void setupCard(MaterialCardView card, String addiction, boolean managesBanner) {
        card.setOnClickListener(v -> {
            if (selectedAddictions.contains(addiction)) {
                // ── DESELECCIONAR ───────────────────────────────────────────
                selectedAddictions.remove(addiction);
                applyDeselectedStyle(card);

                if (managesBanner) {
                    hideBanner();
                }
            } else {
                // ── SELECCIONAR ─────────────────────────────────────────────
                selectedAddictions.add(addiction);
                applySelectedStyle(card);

                if (managesBanner) {
                    showBanner();
                }
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ESTILOS DE SELECCIÓN (igual que la versión anterior)
    // ─────────────────────────────────────────────────────────────────────────

    /** Aplica el estilo visual de "seleccionado" a una card */
    private void applySelectedStyle(MaterialCardView card) {
        card.setStrokeColor(requireContext().getColor(R.color.green_primary));
        card.setStrokeWidth(dpToPx(4));
        card.setCardBackgroundColor(requireContext().getColor(R.color.green_light));
    }

    /** Aplica el estilo visual de "no seleccionado" a una card */
    private void applyDeselectedStyle(MaterialCardView card) {
        card.setStrokeColor(requireContext().getColor(R.color.green_light));
        card.setStrokeWidth(dpToPx(2));
        card.setCardBackgroundColor(requireContext().getColor(R.color.white));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // BANNER DE PERMISOS DIGITALES
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Muestra el banner informativo de permisos con animación de fade-in + slide-down.
     * El banner informa que en el siguiente paso se solicitarán permisos de sistema.
     */
    private void showBanner() {
        if (binding.bannerDigitalPermissions.getVisibility() == View.VISIBLE) return;

        binding.bannerDigitalPermissions.setVisibility(View.VISIBLE);

        // Animación simple: fade in desde arriba
        Animation fadeSlide = AnimationUtils.loadAnimation(requireContext(), android.R.anim.fade_in);
        fadeSlide.setDuration(350);
        binding.bannerDigitalPermissions.startAnimation(fadeSlide);
    }

    /**
     * Oculta el banner con animación de fade-out.
     */
    private void hideBanner() {
        if (binding.bannerDigitalPermissions.getVisibility() == View.GONE) return;

        Animation fadeOut = AnimationUtils.loadAnimation(requireContext(), android.R.anim.fade_out);
        fadeOut.setDuration(250);
        fadeOut.setAnimationListener(new Animation.AnimationListener() {
            @Override public void onAnimationStart(Animation a) {}
            @Override public void onAnimationRepeat(Animation a) {}
            @Override public void onAnimationEnd(Animation a) {
                binding.bannerDigitalPermissions.setVisibility(View.GONE);
            }
        });
        binding.bannerDigitalPermissions.startAnimation(fadeOut);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // API PÚBLICA (usada por OnboardingActivity)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Verifica si el usuario seleccionó al menos una adicción.
     * OnboardingActivity lo usa para validar antes de avanzar.
     */
    public boolean hasSelection() {
        return !selectedAddictions.isEmpty();
    }

    /**
     * Retorna las adicciones seleccionadas para guardar en Firestore.
     * Posibles valores: "alcohol", "tabaco", "digital", "alimentacion"
     */
    public List<String> getSelectedAddictions() {
        return new ArrayList<>(selectedAddictions);
    }

    /**
     * Indica si el usuario seleccionó la adicción Digital.
     * OnboardingActivity lo usa para decidir si insertar el Step 1b
     * (pantalla de permisos) antes del Step 2.
     */
    public boolean isDigitalSelected() {
        return selectedAddictions.contains(ADDICTION_DIGITAL);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /** Convierte dp a px usando la densidad del dispositivo */
    private int dpToPx(int dp) {
        float density = requireContext().getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}