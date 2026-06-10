package com.PUCE.habittracker.ui.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;

import com.PUCE.habittracker.R;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AddAddictionBottomSheet — BottomSheet para agregar una nueva adicción al perfil.
 *
 * RESPONSABILIDAD ÚNICA:
 *   Solo presenta las opciones y notifica la selección al caller.
 *   No escribe en Firestore (eso lo hace DashboardActivity, principio SRP).
 *
 * USO DESDE DashboardActivity:
 *   AddAddictionBottomSheet sheet = AddAddictionBottomSheet.newInstance(userAddictions);
 *   sheet.setOnAddictionSelectedListener(key -> { ... });
 *   sheet.show(getSupportFragmentManager(), AddAddictionBottomSheet.TAG);
 *
 * CATÁLOGO:
 *   Comparte ADDICTION_CATALOG con DashboardActivity (mismas 4 claves).
 *   El BottomSheet filtra las que el usuario ya tiene y solo muestra las pendientes.
 *   Si el usuario ya tiene las 4 nunca se llega aquí (addPlusChipIfNeeded lo previene).
 */
public class AddAddictionBottomSheet extends BottomSheetDialogFragment {

    public static final String TAG = "AddAddictionBottomSheet";
    private static final String ARG_CURRENT = "current_addictions";

    /**
     * Catálogo fijo: las mismas 4 categorías del onboarding.
     * Coherente con DashboardActivity.ADDICTION_CATALOG y fragment_onboarding_step1.xml.
     * Estructura: clave → [emoji, label, descripción]
     */
    public static final Map<String, String[]> CATALOG =
            new LinkedHashMap<String, String[]>() {{
                put("alcohol",      new String[]{"🍺", "Alcohol",      "Bebidas alcohólicas"});
                put("tabaco",       new String[]{"🚬", "Tabaco / Vape","Cigarros y vaporizadores"});
                put("digital",      new String[]{"📱", "Digital",      "Redes • Compras • Juegos"});
                put("alimentacion", new String[]{"🍔", "Alimentación", "Comida compulsiva"});
            }};

    private List<String> currentAddictions;
    private String selectedAddiction = null;
    private OnAddictionSelectedListener listener;

    // Vistas (sin ViewBinding para no requerir un layout nuevo en este paso)
    private LinearLayout containerOptions;
    private MaterialButton btnAddHabit;
    private TextView tvNoMore;

    // ── Factory method ────────────────────────────────────────────────────────

    /**
     * @param currentAddictions Lista de claves que el usuario ya tiene registradas.
     *                          El BottomSheet las excluye automáticamente del listado.
     */
    public static AddAddictionBottomSheet newInstance(List<String> currentAddictions) {
        AddAddictionBottomSheet sheet = new AddAddictionBottomSheet();
        Bundle args = new Bundle();
        args.putStringArrayList(ARG_CURRENT, new ArrayList<>(currentAddictions));
        sheet.setArguments(args);
        return sheet;
    }

    // ── Callback interface ────────────────────────────────────────────────────

    /**
     * Callback desacoplado: DashboardActivity implementa este contrato
     * y recibe la clave de la adicción seleccionada para persistirla.
     */
    public interface OnAddictionSelectedListener {
        void onAddictionSelected(String addictionKey);
    }

    public void setOnAddictionSelectedListener(OnAddictionSelectedListener listener) {
        this.listener = listener;
    }

    // ── Ciclo de vida ─────────────────────────────────────────────────────────

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentAddictions = getArguments().getStringArrayList(ARG_CURRENT);
        }
        if (currentAddictions == null) currentAddictions = new ArrayList<>();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Infla el layout del bottom sheet
        return inflater.inflate(R.layout.bottom_sheet_add_addiction, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        containerOptions = view.findViewById(R.id.containerOptions);
        btnAddHabit      = view.findViewById(R.id.btnAddHabit);
        tvNoMore         = view.findViewById(R.id.tvNoMore);

        buildOptionsList();

        btnAddHabit.setEnabled(false);
        btnAddHabit.setOnClickListener(v -> confirmSelection());
    }

    // ── Construcción dinámica de la lista ─────────────────────────────────────

    /**
     * Itera el catálogo y añade solo las adicciones que el usuario aún no tiene.
     * Si no hay ninguna disponible, muestra el mensaje tvNoMore.
     *
     * NOTA: En condiciones normales este caso nunca ocurre porque DashboardActivity
     * llama a addPlusChipIfNeeded() antes de abrir el sheet. Se mantiene como
     * salvaguarda defensiva.
     */
    private void buildOptionsList() {
        containerOptions.removeAllViews();
        int available = 0;

        for (Map.Entry<String, String[]> entry : CATALOG.entrySet()) {
            String key    = entry.getKey();
            String[] meta = entry.getValue(); // [emoji, label, desc]

            if (currentAddictions.contains(key)) continue; // Ya registrada → saltar

            View row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_addiction_option, containerOptions, false);

            ((TextView)   row.findViewById(R.id.tvOptionEmoji)).setText(meta[0]);
            ((TextView)   row.findViewById(R.id.tvOptionLabel)).setText(meta[1]);
            ((TextView)   row.findViewById(R.id.tvOptionDesc)).setText(meta[2]);
            ((ImageView)  row.findViewById(R.id.ivCheckSelected)).setVisibility(View.INVISIBLE);

            final String addictionKey   = key;
            final String addictionLabel = meta[1];
            row.setOnClickListener(v -> selectRow(v, addictionKey, addictionLabel));

            containerOptions.addView(row);
            available++;
        }

        if (available == 0) {
            tvNoMore.setVisibility(View.VISIBLE);
            btnAddHabit.setEnabled(false);
        }
    }

    /**
     * Marca visualmente la fila seleccionada y habilita el botón de confirmación.
     * Resetea la selección previa antes de aplicar la nueva.
     */
    private void selectRow(View selected, String key, String label) {
        // Quitar selección previa de todas las filas
        for (int i = 0; i < containerOptions.getChildCount(); i++) {
            View child = containerOptions.getChildAt(i);
            child.setBackgroundResource(R.drawable.bg_option_row_normal);
            child.findViewById(R.id.ivCheckSelected).setVisibility(View.INVISIBLE);
        }

        // Marcar la nueva selección
        selected.setBackgroundResource(R.drawable.bg_option_row_selected);
        selected.findViewById(R.id.ivCheckSelected).setVisibility(View.VISIBLE);

        selectedAddiction = key;
        btnAddHabit.setEnabled(true);
        btnAddHabit.setText("Agregar: " + label);
    }

    /**
     * Notifica al listener con la clave seleccionada y cierra el sheet.
     * DashboardActivity se encarga de persistir y actualizar la UI.
     */
    private void confirmSelection() {
        if (selectedAddiction == null || listener == null) return;
        listener.onAddictionSelected(selectedAddiction);
        dismiss();
    }
}