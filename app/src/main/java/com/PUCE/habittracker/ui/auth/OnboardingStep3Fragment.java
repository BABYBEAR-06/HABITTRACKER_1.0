package com.PUCE.habittracker.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.PUCE.habittracker.databinding.FragmentOnboardingStep3Binding;

/**
 * OnboardingStep3Fragment: Paso 3 del onboarding.
 * El usuario define su meta de días con un slider interactivo.
 */
public class OnboardingStep3Fragment extends Fragment {

    private FragmentOnboardingStep3Binding binding;
    private int goalDays = 7;

    public OnboardingStep3Fragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOnboardingStep3Binding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupSlider();
        setupQuickButtons();
    }

    private void setupSlider() {
        binding.goalSlider.addOnChangeListener((slider, value, fromUser) -> {
            goalDays = (int) value;
            binding.tvGoalDays.setText(String.valueOf(goalDays));
            int progress = Math.min((goalDays * 100) / 90, 100);
            binding.goalProgress.setProgressCompat(progress, true);
            updateTip(goalDays);
        });
    }

    private void setupQuickButtons() {
        binding.btn7dias.setOnClickListener(v  -> setGoal(7));
        binding.btn21dias.setOnClickListener(v -> setGoal(21));
        binding.btn30dias.setOnClickListener(v -> setGoal(30));
        binding.btn90dias.setOnClickListener(v -> setGoal(90));
    }

    private void setGoal(int days) {
        goalDays = days;
        binding.goalSlider.setValue(days);
        binding.tvGoalDays.setText(String.valueOf(days));
        int progress = Math.min((days * 100) / 90, 100);
        binding.goalProgress.setProgressCompat(progress, true);
        updateTip(days);
    }

    private void updateTip(int days) {
        String tip;
        if (days <= 7)       tip = "Los primeros 7 días son los más difíciles. ¡Tú puedes!";
        else if (days <= 21) tip = "21 días para formar un nuevo hábito. ¡Es científico!";
        else if (days <= 30) tip = "Un mes completo. Esto cambiará tu vida.";
        else                 tip = "90 días: transformación total. ¡Eres increíble!";
        binding.tvGoalTip.setText(tip);
    }

    /** Llamado desde OnboardingActivity para obtener el valor */
    public int getGoalDays() {
        return goalDays;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // Evitar memory leaks
    }
}