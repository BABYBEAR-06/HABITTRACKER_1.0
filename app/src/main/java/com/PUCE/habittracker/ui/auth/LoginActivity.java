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
import com.PUCE.habittracker.databinding.ActivityLoginBinding;
import com.PUCE.habittracker.ui.dashboard.DashboardActivity;

/**
 * LoginActivity — pantalla de inicio de sesión.
 *
 * CAMBIOS vs versión Firebase:
 *   - authRepository.getCurrentUser() → viewModel.isLoggedIn()
 *   - getAuthSuccess() devuelve Integer (userId) en lugar de FirebaseUser
 *   - Sin Google Sign-In (no disponible sin Firebase Auth)
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Si ya hay sesión activa → ir directo al Dashboard
        if (viewModel.isLoggedIn()) {
            goToDashboard();
            return;
        }

        setupObservers();
        setupClickListeners();
    }

    private void setupObservers() {
        viewModel.getIsLoading().observe(this, loading -> {
            binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnLogin.setEnabled(!loading);
        });

        // authSuccess devuelve userId (Integer) — la Activity solo necesita saber que tuvo éxito
        viewModel.getAuthSuccess().observe(this, userId -> goToDashboard());

        viewModel.getAuthError().observe(this, error ->
                Snackbar.make(binding.getRoot(), error, Snackbar.LENGTH_LONG)
                        .setBackgroundTint(getColor(R.color.error_color))
                        .setTextColor(getColor(android.R.color.white))
                        .show()
        );
    }

    private void setupClickListeners() {
        binding.btnLogin.setOnClickListener(v -> attemptLogin());

        // Google Sign-In no disponible sin Firebase Auth
        binding.btnGoogle.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        "Google Sign-In no disponible en esta versión",
                        Snackbar.LENGTH_SHORT).show()
        );

        binding.tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );

        binding.tvForgotPassword.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        "Recuperación de contraseña próximamente",
                        Snackbar.LENGTH_SHORT).show()
        );
    }

    private void attemptLogin() {
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        String email    = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError("Ingresa tu correo electrónico");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Correo inválido");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError("Ingresa tu contraseña");
            return;
        }
        if (password.length() < 6) {
            binding.tilPassword.setError("Mínimo 6 caracteres");
            return;
        }

        // Delegar al ViewModel — sin pasar authRepository (el ViewModel lo maneja internamente)
        viewModel.loginWithEmail(email, password);
    }

    private void goToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}