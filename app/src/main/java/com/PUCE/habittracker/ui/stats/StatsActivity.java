package com.PUCE.habittracker.ui.stats;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.chip.Chip;

import com.PUCE.habittracker.R;
import com.PUCE.habittracker.data.database.AppDatabase;
import com.PUCE.habittracker.data.entities.Relapse;
import com.PUCE.habittracker.data.entities.Streak;
import com.PUCE.habittracker.data.repository.AuthRepository;
import com.PUCE.habittracker.databinding.ActivityStatsBinding;
import com.PUCE.habittracker.ui.dashboard.DashboardActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * StatsActivity — sin Firebase.
 * Lee rachas, recaídas y logs diarios desde Room en lugar de Firestore.
 */
public class StatsActivity extends AppCompatActivity {

    private ActivityStatsBinding binding;
    private AppDatabase    db;
    private int            userId;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private String   currentAddiction = "";
    private Calendar displayedMonth   = Calendar.getInstance();
    private int      bestStreak       = 0;

    private final Set<Integer> relapseDays = new HashSet<>();
    private final Set<Integer> keptDays    = new HashSet<>();

    private static final Object[][] ACHIEVEMENTS = {
            {"🌱", "Primer día",  "1 día sin recaída",      1},
            {"🔥", "Una semana",  "7 días consecutivos",     7},
            {"💪", "Dos semanas", "14 días consecutivos",   14},
            {"🏆", "Un mes",      "30 días consecutivos",   30},
            {"⭐", "Tres meses",  "90 días consecutivos",   90},
            {"👑", "Medio año",   "180 días consecutivos", 180},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStatsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db     = AppDatabase.getInstance(this);
        userId = new AuthRepository(this).getLoggedUserId();

        setupToolbar();
        setupMonthNavigation();
        setupBottomNavigation();
        loadUserAddictions();
    }

    // ── Setup ─────────────────────────────────────────────────────────────────

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null)
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        updateMonthLabel();
    }

    private void setupMonthNavigation() {
        binding.btnPrevMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, -1);
            updateMonthLabel();
            if (!currentAddiction.isEmpty()) loadAllStatsData();
        });
        binding.btnNextMonth.setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            if (displayedMonth.before(now) ||
                    displayedMonth.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                            displayedMonth.get(Calendar.MONTH) < now.get(Calendar.MONTH)) {
                displayedMonth.add(Calendar.MONTH, 1);
                updateMonthLabel();
                if (!currentAddiction.isEmpty()) loadAllStatsData();
            }
        });
    }

    private void updateMonthLabel() {
        String monthName = new SimpleDateFormat("MMMM yyyy",
                new Locale("es", "ES")).format(displayedMonth.getTime());
        binding.tvCurrentMonth.setText(capitalize(monthName));
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_stats);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            if (id == R.id.nav_stats) return true;
            return false;
        });
    }

    // ── Carga de adicciones desde Room ────────────────────────────────────────

    private void loadUserAddictions() {
        db.userDao().getUserAddictions(userId).observe(this, addictions -> {
            if (addictions == null || addictions.isEmpty()) return;
            buildChips(addictions);
        });
    }

    private void buildChips(List<String> addictions) {
        binding.chipGroupStats.removeAllViews();
        Map<String, String> labels = new HashMap<>();
        labels.put("alcohol",      "🍺 Alcohol");
        labels.put("tabaco",       "🚬 Tabaco");
        labels.put("digital",      "📱 Digital");
        labels.put("alimentacion", "🍔 Alimentación");

        boolean first = true;
        for (String addiction : addictions) {
            Chip chip = new Chip(this);
            chip.setText(labels.getOrDefault(addiction, addiction));
            chip.setCheckable(true);
            chip.setChecked(first);
            chip.setChipBackgroundColorResource(R.color.chip_selector);
            final String key = addiction;
            chip.setOnCheckedChangeListener((btn, isChecked) -> {
                if (isChecked) { currentAddiction = key; loadAllStatsData(); }
            });
            binding.chipGroupStats.addView(chip);
            if (first) { currentAddiction = addiction; loadAllStatsData(); first = false; }
        }
    }

    // ── Carga de datos desde Room ─────────────────────────────────────────────

    private void loadAllStatsData() {
        relapseDays.clear();
        keptDays.clear();
        loadStreakData();
        loadMonthRelapses();
    }
    private String streakStartDate = null;

    private void loadStreakData() {
        db.streakDao().getStreak(userId, currentAddiction).observe(this, streak -> {
            if (streak == null) return;
            bestStreak      = streak.bestStreak;
            streakStartDate = streak.startDate; // ← guardar fecha de inicio
            binding.tvStatsCurrentStreak.setText(String.valueOf(streak.currentStreak));
            buildAchievements();
        });
    }

    private void loadMonthRelapses() {
        db.relapseDao().getRelapses(userId, currentAddiction).observe(this, relapses -> {
            relapseDays.clear();
            int year  = displayedMonth.get(Calendar.YEAR);
            int month = displayedMonth.get(Calendar.MONTH) + 1;
            String prefix = String.format("%04d-%02d", year, month);

            for (Relapse r : relapses) {
                if (r.date != null && r.date.startsWith(prefix)) {
                    try {
                        relapseDays.add(Integer.parseInt(r.date.substring(8, 10)));
                    } catch (NumberFormatException ignored) {}
                }
            }

            buildKeptDays();
            buildCalendar();
            buildMonthSummary();
            buildWeeklyChart();
            buildRelapseHistory(relapses, prefix);
        });
    }

    private void buildKeptDays() {
        keptDays.clear();
        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_MONTH);
        boolean isCurrentMonth =
                now.get(Calendar.YEAR)  == displayedMonth.get(Calendar.YEAR) &&
                        now.get(Calendar.MONTH) == displayedMonth.get(Calendar.MONTH);

        // Determinar desde qué día del mes empieza a contar
        int startDay = 1;
        if (streakStartDate != null) {
            try {
                Calendar startCal = Calendar.getInstance();
                startCal.setTime(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .parse(streakStartDate));

                boolean startIsThisMonth =
                        startCal.get(Calendar.YEAR)  == displayedMonth.get(Calendar.YEAR) &&
                                startCal.get(Calendar.MONTH) == displayedMonth.get(Calendar.MONTH);

                // Si la racha empezó en un mes anterior a este, no hay días cumplidos
                // (no tenemos datos históricos reales)
                if (!isCurrentMonth && startCal.after(displayedMonth)) return;

                // Si la racha empezó este mismo mes, contar desde ese día
                if (startIsThisMonth) {
                    startDay = startCal.get(Calendar.DAY_OF_MONTH);
                } else if (!isCurrentMonth) {
                    // Mes pasado antes del inicio de la racha → nada que mostrar
                    return;
                }
            } catch (Exception ignored) {}
        }

        if (!isCurrentMonth) return; // Solo pintar el mes actual

        // Mes actual: desde startDay hasta ayer sin recaída = cumplido
        int lastDay = today - 1;
        for (int day = startDay; day <= lastDay; day++) {
            if (!relapseDays.contains(day)) keptDays.add(day);
        }
    }

    // ── Resumen del mes ───────────────────────────────────────────────────────

    private void buildMonthSummary() {
        int daysLogged = keptDays.size() + relapseDays.size();
        int successRate = daysLogged > 0 ? (keptDays.size() * 100) / daysLogged : 0;
        binding.tvDaysKept.setText(String.valueOf(keptDays.size()));
        binding.tvSuccessRate.setText(successRate + "%");
    }

    // ── Calendario ────────────────────────────────────────────────────────────

    private void buildCalendar() {
        binding.calendarGrid.removeAllViews();
        Calendar cal = (Calendar) displayedMonth.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);

        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int offset = (firstDayOfWeek == Calendar.SUNDAY) ? 6 : firstDayOfWeek - Calendar.MONDAY;
        int daysInMonth  = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar today   = Calendar.getInstance();
        int todayDay     = today.get(Calendar.DAY_OF_MONTH);
        boolean isCurrent =
                today.get(Calendar.YEAR)  == displayedMonth.get(Calendar.YEAR) &&
                        today.get(Calendar.MONTH) == displayedMonth.get(Calendar.MONTH);

        int cellSize   = (int)(40 * getResources().getDisplayMetrics().density);
        int cellMargin = (int)(2  * getResources().getDisplayMetrics().density);

        for (int i = 0; i < offset; i++) addEmptyCell(cellSize, cellMargin);
        for (int day = 1; day <= daysInMonth; day++)
            addDayCell(day, cellSize, cellMargin, isCurrent, todayDay);
    }

    private void addDayCell(int day, int size, int margin, boolean isCurrent, int todayDay) {
        boolean isRelapse = relapseDays.contains(day);
        boolean isKept    = keptDays.contains(day);
        boolean isToday   = isCurrent && day == todayDay;
        boolean isFuture  = isCurrent && day > todayDay;

        FrameLayout container = new FrameLayout(this);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = size; params.height = size;
        params.setMargins(margin, margin, margin, margin);
        container.setLayoutParams(params);

        View circle = new View(this);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                size - margin * 2, size - margin * 2);
        cp.gravity = Gravity.CENTER;
        circle.setLayoutParams(cp);

        if      (isRelapse) circle.setBackgroundResource(R.drawable.bg_calendar_relapse);
        else if (isKept)    circle.setBackgroundResource(R.drawable.bg_calendar_kept);
        else if (isToday)   circle.setBackgroundResource(R.drawable.bg_calendar_today);
        else                circle.setBackgroundResource(R.drawable.bg_calendar_empty);

        TextView tv = new TextView(this);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tp.gravity = Gravity.CENTER;
        tv.setLayoutParams(tp);
        tv.setText(String.valueOf(day));
        tv.setTextSize(11);
        tv.setGravity(Gravity.CENTER);

        if (isRelapse || isKept) {
            tv.setTextColor(Color.WHITE);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
        } else if (isFuture) {
            tv.setTextColor(ContextCompat.getColor(this, R.color.green_light));
        } else {
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        }

        container.addView(circle);
        container.addView(tv);
        binding.calendarGrid.addView(container);
    }

    private void addEmptyCell(int size, int margin) {
        View empty = new View(this);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = size; p.height = size;
        p.setMargins(margin, margin, margin, margin);
        empty.setLayoutParams(p);
        binding.calendarGrid.addView(empty);
    }

    // ── Gráfico semanal ───────────────────────────────────────────────────────

    private void buildWeeklyChart() {
        int[] weeklyCounts = new int[5];
        for (int day : keptDays) {
            int week = (day - 1) / 7;
            if (week < 5) weeklyCounts[week]++;
        }

        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < 5; i++) entries.add(new BarEntry(i, weeklyCounts[i]));

        BarDataSet dataSet = new BarDataSet(entries, "Días cumplidos");
        dataSet.setColor(ContextCompat.getColor(this, R.color.green_primary));
        dataSet.setValueTextColor(ContextCompat.getColor(this, R.color.green_dark));
        dataSet.setValueTextSize(11f);

        BarChart chart = binding.barChartWeekly;
        chart.setData(new BarData(dataSet));
        chart.setDrawGridBackground(false);
        chart.setDrawBorders(false);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setFitBars(true);
        chart.animateY(800);

        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(
                new String[]{"Sem 1","Sem 2","Sem 3","Sem 4","Sem 5"}));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(ContextCompat.getColor(this, R.color.gray_medium));
        xAxis.setTextSize(11f);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(7f);
        leftAxis.setGranularity(1f);
        leftAxis.setTextColor(ContextCompat.getColor(this, R.color.gray_medium));
        leftAxis.setTextSize(11f);
        chart.getAxisRight().setEnabled(false);
        chart.invalidate();
    }

    // ── Historial de recaídas ─────────────────────────────────────────────────

    private void buildRelapseHistory(List<Relapse> allRelapses, String prefix) {
        int childCount = binding.containerRelapseHistory.getChildCount();
        if (childCount > 1) binding.containerRelapseHistory.removeViews(1, childCount - 1);

        List<Relapse> monthRelapses = new ArrayList<>();
        for (Relapse r : allRelapses) {
            if (r.date != null && r.date.startsWith(prefix)) monthRelapses.add(r);
        }
        monthRelapses.sort((a, b) -> {
            if (a.date == null || b.date == null) return 0;
            return b.date.compareTo(a.date);
        });

        if (monthRelapses.isEmpty()) {
            binding.tvNoRelapses.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvNoRelapses.setVisibility(View.GONE);
        for (Relapse r : monthRelapses) addRelapseHistoryItem(r);
    }

    private void addRelapseHistoryItem(Relapse relapse) {
        String dateReadable = relapse.date != null ? relapse.date : "--";
        try {
            java.util.Date d = new SimpleDateFormat("yyyy-MM-dd",
                    Locale.getDefault()).parse(relapse.date);
            if (d != null) dateReadable = new SimpleDateFormat("d 'de' MMMM",
                    new Locale("es", "ES")).format(d);
        } catch (Exception ignored) {}

        View divider = new View(this);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        divider.setLayoutParams(dp);
        divider.setBackgroundColor(ContextCompat.getColor(this, R.color.green_light));
        binding.containerRelapseHistory.addView(divider);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int pv = (int)(10 * getResources().getDisplayMetrics().density);
        row.setPadding(0, pv, 0, pv);

        TextView tvIcon = new TextView(this);
        tvIcon.setText("⚠️");
        tvIcon.setTextSize(18);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ip.setMarginEnd((int)(12 * getResources().getDisplayMetrics().density));
        tvIcon.setLayoutParams(ip);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvDate = new TextView(this);
        tvDate.setText(capitalize(dateReadable));
        tvDate.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        tvDate.setTextSize(13);
        tvDate.setTypeface(null, android.graphics.Typeface.BOLD);

        String mood = (relapse.moodEmoji != null ? relapse.moodEmoji : "😐") + " " +
                (relapse.moodLabel != null ? relapse.moodLabel : "");
        TextView tvDetail = new TextView(this);
        tvDetail.setText("Racha al momento: " + relapse.streakAtRelapse + " días · " + mood);
        tvDetail.setTextColor(ContextCompat.getColor(this, R.color.gray_medium));
        tvDetail.setTextSize(11);

        textCol.addView(tvDate);
        textCol.addView(tvDetail);
        row.addView(tvIcon);
        row.addView(textCol);
        binding.containerRelapseHistory.addView(row);
    }

    // ── Logros ────────────────────────────────────────────────────────────────

    private void buildAchievements() {
        binding.achievementsGrid.removeAllViews();
        int cellSize = (int)(90 * getResources().getDisplayMetrics().density);
        int margin   = (int)(6  * getResources().getDisplayMetrics().density);

        for (Object[] a : ACHIEVEMENTS) {
            boolean unlocked = bestStreak >= (int) a[3];
            addAchievementBadge((String)a[0], (String)a[1], (String)a[2],
                    unlocked, cellSize, margin);
        }
    }

    private void addAchievementBadge(String emoji, String title, String desc,
                                     boolean unlocked, int cellSize, int margin) {
        LinearLayout badge = new LinearLayout(this);
        badge.setOrientation(LinearLayout.VERTICAL);
        badge.setGravity(Gravity.CENTER);

        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width  = cellSize;
        p.height = GridLayout.LayoutParams.WRAP_CONTENT;
        p.setMargins(margin, margin, margin, margin);
        badge.setLayoutParams(p);
        badge.setBackgroundColor(ContextCompat.getColor(this,
                unlocked ? R.color.green_light : R.color.background_light));
        int pad = (int)(10 * getResources().getDisplayMetrics().density);
        badge.setPadding(pad, pad, pad, pad);

        TextView tvEmoji = new TextView(this);
        tvEmoji.setText(emoji); tvEmoji.setTextSize(28);
        tvEmoji.setGravity(Gravity.CENTER);
        tvEmoji.setAlpha(unlocked ? 1.0f : 0.35f);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title); tvTitle.setTextSize(11);
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(ContextCompat.getColor(this,
                unlocked ? R.color.green_dark : R.color.gray_medium));

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc); tvDesc.setTextSize(9);
        tvDesc.setGravity(Gravity.CENTER);
        tvDesc.setTextColor(ContextCompat.getColor(this, R.color.gray_medium));

        if (!unlocked) {
            TextView tvLock = new TextView(this);
            tvLock.setText("🔒"); tvLock.setTextSize(12);
            tvLock.setGravity(Gravity.CENTER);
            badge.addView(tvLock);
        }
        badge.addView(tvEmoji); badge.addView(tvTitle); badge.addView(tvDesc);
        binding.achievementsGrid.addView(badge);
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
        binding = null;
    }
}