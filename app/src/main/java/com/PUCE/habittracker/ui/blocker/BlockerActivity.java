package com.PUCE.habittracker.ui.blocker;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;

import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.Relapse;
import com.PUCE.habittracker.data.repository.AuthRepository;
import com.PUCE.habittracker.databinding.ActivityBlockerBinding;
import com.PUCE.habittracker.utils.BlockRulesManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * BlockerActivity — Pantalla motivacional sobre apps bloqueadas.
 * Sin Firebase: logRelapse() escribe en Room (tabla relapses).
 */
public class BlockerActivity extends AppCompatActivity {

    public static final String EXTRA_BLOCKED_PACKAGE = "blocked_package";

    private ActivityBlockerBinding binding;
    private String         blockedPackage;
    private CountDownTimer countDownTimer;
    private int            userId;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private static final String[] FRASES = {
            "Cada vez que resistes, te vuelves más fuerte. 💪",
            "Tu futuro yo te lo agradecerá. 🌟",
            "Un momento de pausa puede cambiar tu día. 🌿",
            "Tú tienes el control. Siempre. ✨",
            "Pequeñas victorias construyen grandes cambios. 🏆",
            "Respira. Este impulso pasará en minutos. 🌬️",
            "Estás construyendo una mejor versión de ti. 🚀",
            "La disciplina es elegirte a ti mismo. 💚"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBlockerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        userId         = new AuthRepository(this).getLoggedUserId();
        blockedPackage = getIntent().getStringExtra(EXTRA_BLOCKED_PACKAGE);

        setupUI();
        setupButtons();
    }

    private void setupUI() {
        binding.textAppName.setText(getAppName(blockedPackage));
        binding.textMotivation.setText(FRASES[new Random().nextInt(FRASES.length)]);

        BlockRulesManager manager = BlockRulesManager.getInstance(this);
        long remainingMinutes = manager.getRemainingMinutes(blockedPackage);

        if (remainingMinutes == -1) {
            binding.textTimeRemaining.setText("Bloqueo activo");
        } else if (remainingMinutes == 0) {
            binding.textTimeRemaining.setText("Bloqueo por tiempo completado");
        } else {
            binding.textTimeRemaining.setText(remainingMinutes + " min restantes");
        }
    }

    private void setupButtons() {
        binding.btnGoBack.setOnClickListener(v -> goToHome());
        binding.btnTemporaryUnlock.setOnClickListener(v -> {
            logRelapse();
            BlockRulesManager.getInstance(this).grantTemporaryUnblock(blockedPackage);
            startCountdown();
        });
    }

    private void startCountdown() {
        binding.btnGoBack.setEnabled(false);
        binding.btnTemporaryUnlock.setEnabled(false);
        binding.textMotivation.setText("Tienes 5 minutos. Úsalos conscientemente. ⏱️");

        countDownTimer = new CountDownTimer(5 * 60 * 1000L, 1000) {
            @Override public void onTick(long ms) {
                long mins = ms / 60000;
                long secs = (ms % 60000) / 1000;
                binding.btnTemporaryUnlock.setText(
                        String.format("Tiempo restante: %d:%02d", mins, secs));
            }
            @Override public void onFinish() { finish(); }
        }.start();

        finish();
    }

    /**
     * Registra el desbloqueo temporal como recaída en Room.
     * Reemplaza la escritura en Firestore.
     */
    private void logRelapse() {
        if (userId == -1) return;
        executor.execute(() -> {
            Relapse relapse = new Relapse();
            relapse.userId          = userId;
            relapse.addictionKey    = "digital";
            relapse.addictionName   = "Digital";
            relapse.date            = new SimpleDateFormat("yyyy-MM-dd",
                    Locale.getDefault()).format(new Date());
            relapse.streakAtRelapse = 0;
            relapse.moodEmoji       = "📱";
            relapse.moodLabel       = "Desbloqueo temporal";
            relapse.timestamp       = System.currentTimeMillis();
            AppDatabase.getInstance(this).relapseDao().insertRelapse(relapse);
        });
    }

    private String getAppName(String packageName) {
        if (packageName == null) return "App bloqueada";
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            return pm.getApplicationLabel(info).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return packageName;
        }
    }

    private void goToHome() {
        android.content.Intent homeIntent =
                new android.content.Intent(android.content.Intent.ACTION_MAIN);
        homeIntent.addCategory(android.content.Intent.CATEGORY_HOME);
        homeIntent.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(homeIntent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
        executor.shutdownNow();
        binding = null;
    }
}