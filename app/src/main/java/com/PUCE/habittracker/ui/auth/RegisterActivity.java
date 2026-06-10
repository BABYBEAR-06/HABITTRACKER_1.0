package com.PUCE.habittracker.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.PUCE.habittracker.R;
import com.PUCE.habittracker.databinding.ActivityRegisterBinding;

/**
 * RegisterActivity — pantalla de registro de nuevo usuario.
 *
 * CAMBIOS vs versión Firebase:
 *   - Sin authRepository local (el ViewModel lo maneja internamente)
 *   - registerWithEmail recibe name como primer parámetro (necesario para Room)
 *   - getAuthSuccess() devuelve Integer (userId) en lugar de FirebaseUser
 *   - Al registrarse exitosamente → navega al Onboarding
 */
public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        setupObservers();
        setupClickListeners();
    }

    private void setupObservers() {
        viewModel.getIsLoading().observe(this, loading -> {
            binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnRegister.setEnabled(!loading);
        });

        // Al registrarse exitosamente → ir al Onboarding
        viewModel.getAuthSuccess().observe(this, userId -> {
            Intent intent = new Intent(this, OnboardingActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        viewModel.getAuthError().observe(this, error ->
                Snackbar.make(binding.getRoot(), error, Snackbar.LENGTH_LONG)
                        .setBackgroundTint(getColor(R.color.error_color))
                        .setTextColor(getColor(android.R.color.white))
                        .show()
        );
    }

    private void setupClickListeners() {
        binding.btnRegister.setOnClickListener(v -> attemptRegister());

        binding.tvLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void attemptRegister() {
        binding.tilName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);

        String name     = binding.etName.getText().toString().trim();
        String email    = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String confirm  = binding.etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            binding.tilName.setError("Ingresa tu nombre");
            return;
        }
        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError("Ingresa tu correo");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Correo inválido");
            return;
        }
        if (password.length() < 6) {
            binding.tilPassword.setError("Mínimo 6 caracteres");
            return;
        }
        if (!password.equals(confirm)) {
            binding.tilConfirmPassword.setError("Las contraseñas no coinciden");
            return;
        }

        // name es obligatorio para crear el perfil en Room
        viewModel.register(name, email, password);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}