package com.PUCE.habittracker.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.PUCE.habittracker.R;
import com.PUCE.habittracker.databinding.FragmentOnboardingStep2Binding;

/**
 * OnboardingStep2Fragment: Paso 2 del onboarding.
 * El usuario selecciona su motivación principal para el cambio.
 */
public class OnboardingStep2Fragment extends Fragment {

    private FragmentOnboardingStep2Binding binding;
    private String selectedMotivation = "";
    private MaterialCardView lastSelected = null;

    public OnboardingStep2Fragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOnboardingStep2Binding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupMotivationCards();
    }

    private void setupMotivationCards() {
        setupCard(binding.cardMotiveSalud,    "Por mi salud",        binding.checkSalud);
        setupCard(binding.cardMotiveFamilia,  "Por mi familia",      binding.checkFamilia);
        setupCard(binding.cardMotiveEconomia, "Por mi economía",     binding.checkEconomia);
        setupCard(binding.cardMotiveMental,   "Por mi salud mental", binding.checkMental);
    }

    private void setupCard(MaterialCardView card, String motivation, View checkIcon) {
        card.setOnClickListener(v -> {
            // Resetear card anterior
            if (lastSelected != null) {
                lastSelected.setStrokeColor(requireContext().getColor(R.color.green_light));
                lastSelected.setCardBackgroundColor(requireContext().getColor(R.color.white));
            }
            // Ocultar todos los checks
            binding.checkSalud.setVisibility(View.GONE);
            binding.checkFamilia.setVisibility(View.GONE);
            binding.checkEconomia.setVisibility(View.GONE);
            binding.checkMental.setVisibility(View.GONE);

            // Resaltar seleccionada
            card.setStrokeColor(requireContext().getColor(R.color.green_primary));
            card.setCardBackgroundColor(requireContext().getColor(R.color.green_light));
            checkIcon.setVisibility(View.VISIBLE);
            selectedMotivation = motivation;
            lastSelected = card;
        });
    }

    /**
     * Retorna la motivación — primero el campo libre, si no la opción seleccionada.
     */
    public String getMotivation() {
        String custom = binding.etCustomReason.getText() != null
                ? binding.etCustomReason.getText().toString().trim()
                : "";
        return !custom.isEmpty() ? custom : selectedMotivation;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}