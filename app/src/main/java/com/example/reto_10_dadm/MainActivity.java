package com.example.reto_10_dadm;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.activity.ComponentActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends ComponentActivity {

    private static final String BASE = "https://www.datos.gov.co/resource/npze-txrn.json";
    private final OkHttpClient client = new OkHttpClient();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private LinearLayout filtersContainer;
    private EditText etLimit, etOffset;
    private ProgressBar progress;
    private ResultAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        filtersContainer = findViewById(R.id.filtersContainer);
        etLimit = findViewById(R.id.etLimit);
        etOffset = findViewById(R.id.etOffset);
        progress = findViewById(R.id.progress);

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new ResultAdapter(item -> {
        });
        rv.setAdapter(adapter);

        // Filtros iniciales útiles
        addFilterRow("vigencia", "2019-2");
        addFilterRow("genero", "Hombre");

        findViewById(R.id.btnAddFilter).setOnClickListener(v -> addFilterRow("", ""));
        findViewById(R.id.btnClearFilters).setOnClickListener(v -> filtersContainer.removeAllViews());
        findViewById(R.id.btnFetch).setOnClickListener(v -> fetch());
    }

    private void addFilterRow(String key, String value) {
        View row = LayoutInflater.from(this).inflate(R.layout.row_filter, filtersContainer, false);
        EditText etKey = row.findViewById(R.id.etKey);
        EditText etValue = row.findViewById(R.id.etValue);
        Button btnRemove = row.findViewById(R.id.btnRemove);
        etKey.setText(key);
        etValue.setText(value);
        btnRemove.setOnClickListener(v -> filtersContainer.removeView(row));
        filtersContainer.addView(row);
    }

    private Map<String, String> collectFilters() {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < filtersContainer.getChildCount(); i++) {
            View row = filtersContainer.getChildAt(i);
            EditText etKey = row.findViewById(R.id.etKey);
            EditText etValue = row.findViewById(R.id.etValue);
            String k = etKey.getText().toString().trim();
            String v = etValue.getText().toString().trim();
            if (!k.isEmpty() && !v.isEmpty()) map.put(k, v);
        }
        return map;
    }

    private String buildUrlSimple(Map<String, String> filters, Integer limit, Integer offset) {
        HttpUrl.Builder b = HttpUrl.parse(BASE).newBuilder();
        if (limit != null) b.addQueryParameter("$limit", String.valueOf(limit));
        if (offset != null) b.addQueryParameter("$offset", String.valueOf(offset));
        for (Map.Entry<String, String> e : filters.entrySet()) {
            b.addQueryParameter(e.getKey(), e.getValue());
        }
        return b.build().toString();
    }

    private void fetch() {
        int limit = parseIntOr(etLimit.getText().toString(), 50);
        Integer offset = null;
        String offStr = etOffset.getText().toString().trim();
        if (!offStr.isEmpty()) offset = parseIntOr(offStr, 0);

        Map<String, String> filters = collectFilters();
        String url = buildUrlSimple(filters, limit, offset);

        progress.setVisibility(View.VISIBLE);
        adapter.submitList(new ArrayList<>());

        io.execute(() -> {
            List<UIItem> items;
            try {
                Request req = new Request.Builder().url(url).get().build();
                try (Response resp = client.newCall(req).execute()) {
                    if (!resp.isSuccessful()) throw new IOException("HTTP " + resp.code());
                    String body = resp.body() != null ? resp.body().string() : "[]";
                    items = parseItems(new JSONArray(body));
                }
            } catch (Exception ex) {
                items = new ArrayList<>();
                items.add(new UIItem("Error", ex.getMessage() != null ? ex.getMessage() : ex.toString(), null));
            }

            List<UIItem> finalItems = items;
            runOnUiThread(() -> {
                progress.setVisibility(View.GONE);
                adapter.submitList(finalItems);
            });
        });
    }

    private int parseIntOr(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private List<UIItem> parseItems(JSONArray arr) {
        List<UIItem> out = new ArrayList<>(arr.length());
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            out.add(new UIItem(guessTitle(o), summarize(o), o));
        }
        return out;
    }

    private String guessTitle(JSONObject o) {
        String[] preferred = new String[]{"programa", "facultad", "sede", "vigencia"};
        for (String p : preferred)
            if (o.has(p)) {
                String v = o.optString(p);
                if (v != null && !v.isEmpty()) return v;
            }
        Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            Object v = o.opt(k);
            if (v instanceof String && !((String) v).isEmpty()) return (String) v;
        }
        return o.toString();
    }

    private String summarize(JSONObject o) {
        StringBuilder sb = new StringBuilder();
        append(sb, "Vigencia", o.optString("vigencia", null));
        append(sb, "Género", o.optString("genero", null));
        append(sb, "Estado civil", o.optString("estado_civil", null));
        append(sb, "Facultad", o.optString("facultad", null));
        append(sb, "Programa", o.optString("programa", null));
        append(sb, "Sede", o.optString("sede", null));
        append(sb, "Dep. Colegio", o.optString("depa_pro_colegio", null));
        append(sb, "Ciudad Residencia", o.optString("ciudad_resi", null));
        append(sb, "Estrato", o.optString("estrato", null));
        return sb.toString().trim();
    }

    private void append(StringBuilder sb, String label, String value) {
        if (value != null && !value.isEmpty() && !"null".equalsIgnoreCase(value)) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(label).append(": ").append(value);
        }
    }

    // ===== UIItem + Adapter =====

    public static class UIItem {
        public final String title;
        public final String sub;
        public final JSONObject raw;

        public UIItem(String t, String s, JSONObject r) {
            title = t;
            sub = s;
            raw = r;
        }
    }
}