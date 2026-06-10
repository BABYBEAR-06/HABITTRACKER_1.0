package com.PUCE.habittracker;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.PUCE.habittracker.data.repository.AuthRepository;
import com.PUCE.habittracker.ui.auth.LoginActivity;
import com.PUCE.habittracker.ui.dashboard.DashboardActivity;

/**
 * MainActivity — Punto de entrada de la app.
 *
 * LÓGICA DE SESIÓN:
 *   AuthRepository guarda el userId en SharedPreferences al hacer login.
 *   Si getLoggedUserId() != -1 → hay sesión activa → ir al Dashboard.
 *   Si no hay sesión → ir al Login.
 *
 * Esta Activity no tiene layout propio: solo redirige y termina.
 * No queda en el back stack gracias a finish().
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AuthRepository authRepository = new AuthRepository(this);

        if (authRepository.isLoggedIn()) {
            startActivity(new Intent(this, DashboardActivity.class));
        } else {
            startActivity(new Intent(this, LoginActivity.class));
        }
        finish();
    }
}