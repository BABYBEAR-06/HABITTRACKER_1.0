package com.PUCE.habittracker.ui.auth;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.PUCE.habittracker.R;
import com.PUCE.habittracker.databinding.FragmentOnboardingStep1bBinding;
import com.PUCE.habittracker.utils.PermissionHelper;

/**
 * OnboardingStep1bFragment — Paso 1.5: Permisos del sistema para bloqueo digital.
 * Solo se muestra si el usuario seleccionó "Digital" en el Step 1.
 */
public class OnboardingStep1bFragment extends Fragment {

    private FragmentOnboardingStep1bBinding binding;
    private boolean skipped = false;

    public OnboardingStep1bFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOnboardingStep1bBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Subrayado del texto "Omitir" por código (android:textDecoration no existe en Android)
        binding.tvSkipPermissions.setPaintFlags(
                binding.tvSkipPermissions.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG
        );

        setupButtons();
        updatePermissionStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePermissionStatus();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // BOTONES
    // ─────────────────────────────────────────────────────────────────────────

    private void setupButtons() {

        binding.btnGrantUsage.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            startActivity(intent);
        });

        binding.btnGrantAccessibility.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
        });

        binding.tvSkipPermissions.setOnClickListener(v -> {
            skipped = true;
            if (getActivity() instanceof OnboardingActivity) {
                ((OnboardingActivity) getActivity()).onPermissionsSkipped();
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ACTUALIZACIÓN DE BADGES
    // ─────────────────────────────────────────────────────────────────────────

    private void updatePermissionStatus() {
        boolean usageGranted         = PermissionHelper.hasUsageStatsPermission(requireContext());
        boolean accessibilityGranted = PermissionHelper.isAccessibilityServiceEnabled(requireContext());

        updateBadge(
                binding.badgeUsageStatus,
                binding.cardPermissionUsage,
                binding.btnGrantUsage,
                usageGranted
        );

        updateBadge(
                binding.badgeAccessibilityStatus,
                binding.cardPermissionAccessibility,
                binding.btnGrantAccessibility,
                accessibilityGranted
        );
    }

    private void updateBadge(
            android.widget.TextView badge,
            com.google.android.material.card.MaterialCardView card,
            com.google.android.material.button.MaterialButton button,
            boolean granted
    ) {
        int densityDpi = Math.round(
                requireContext().getResources().getDisplayMetrics().density
        );

        if (granted) {
            badge.setText("✓ Activo");
            badge.setTextColor(requireContext().getColor(R.color.green_dark));
            badge.setBackgroundResource(R.drawable.bg_badge_active);
            card.setStrokeColor(requireContext().getColor(R.color.green_primary));
            card.setStrokeWidth(densityDpi * 2);
            button.setEnabled(false);
            button.setText("Permiso activo ✓");
            button.setBackgroundTintList(
                    ContextCompat.getColorStateList(requireContext(), R.color.gray_medium)
            );
        } else {
            badge.setText("Pendiente");
            badge.setTextColor(requireContext().getColor(R.color.gray_medium));
            badge.setBackgroundResource(R.drawable.bg_badge_pending);
            card.setStrokeColor(requireContext().getColor(R.color.green_light));
            card.setStrokeWidth(densityDpi * 2);
            button.setEnabled(true);
            button.setText("Activar en Ajustes");
            button.setBackgroundTintList(
                    ContextCompat.getColorStateList(requireContext(), R.color.green_primary)
            );
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // API PÚBLICA
    // ─────────────────────────────────────────────────────────────────────────

    public boolean areAllPermissionsGranted() {
        return PermissionHelper.hasUsageStatsPermission(requireContext())
                && PermissionHelper.isAccessibilityServiceEnabled(requireContext());
    }

    public boolean wasSkipped() {
        return skipped;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}