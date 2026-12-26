package com.clashgenius.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

public class MainActivity extends Activity {

    private List<Card> cardCatalog;

    private final int BG = Color.rgb(7, 15, 34);
    private final int PANEL = Color.rgb(12, 27, 57);
    private final int BLUE = Color.rgb(42, 164, 255);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(174, 195, 224);
    private final int PINK = Color.rgb(235, 65, 235);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            cardCatalog = CardCatalog.load(this);
            android.util.Log.i("ClashGenius", "Cartas cargadas: " + cardCatalog.size());
        } catch (Exception e) {
            android.util.Log.e("ClashGenius", "Error al cargar el catálogo", e);
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(20));

        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            if (Build.VERSION.SDK_INT >= 30) {
                top = insets.getInsets(
                    android.view.WindowInsets.Type.statusBars()
                ).top;
            } else {
                top = insets.getSystemWindowInsetTop();
            }

            view.setPadding(dp(12), dp(12) + top,
                    dp(12), dp(20));
            return insets;
        });

        scroll.addView(root);

        root.addView(text("♛ CLASHGENIUS 1.0", 27, BLUE, true));
        root.addView(text("ASISTENTE INTELIGENTE DE CLASH ROYALE",
                11, MUTED, true));

        LinearLayout elixir = panel();
        elixir.addView(text("💧 ELIXIR DEL RIVAL (APROX.)",
                17, WHITE, true));
        elixir.addView(text("6.5 / 10", 34, PINK, true));
        elixir.addView(text("■■■■■■■■□□", 23, PINK, true));
        elixir.addView(text("⚔ Fase: Normal     x2 en: 1:00",
                14, WHITE, true));
        elixir.addView(text("◷ Tiempo de partida: 0:42",
                14, MUTED, false));
        root.addView(elixir);

        root.addView(text("👑 MAZO DEL RIVAL  ·  8 / 8",
                19, WHITE, true));

        LinearLayout deck = panel();
        String[] cards = {
                "🐗\nMontapuercos\n4",
                "🪓\nValquiria\n4",
                "🔥\nBola de fuego\n4",
                "💣\nCañón\n3",
                "🎯\nMosquetera\n4",
                "💀\nEsqueletos\n1",
                "🌋\nTerremoto\n3",
                "❄\nEspíritu de hielo\n1"
        };

        for (int i = 0; i < cards.length; i += 2) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);

            line.addView(card(cards[i]), new LinearLayout.LayoutParams(
                    0, dp(112), 1));
            line.addView(card(cards[i + 1]), new LinearLayout.LayoutParams(
                    0, dp(112), 1));

            deck.addView(line);
        }
        root.addView(deck);

        root.addView(text("🔄 CICLO DEL RIVAL", 19, WHITE, true));

        LinearLayout cycle = panel();
        String[] names = {
                "Montapuercos", "Valquiria", "Bola de fuego",
                "Cañón", "Mosquetera", "Esqueletos",
                "Terremoto", "Espíritu de hielo"
        };

        String[] status = {
                "Disponible", "1 carta", "3 cartas", "Disponible",
                "2 cartas", "Disponible", "3 cartas", "1 carta"
        };

        for (int i = 0; i < names.length; i++) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(5), dp(7), dp(5), dp(7));

            TextView name = text(names[i], 14, WHITE, true);
            line.addView(name, new LinearLayout.LayoutParams(
                    0, dp(35), 1));

            TextView state = text(status[i], 12,
                    status[i].equals("Disponible")
                            ? Color.rgb(80, 230, 130)
                            : Color.rgb(255, 205, 65), true);

            line.addView(state);
            cycle.addView(line);
            cycle.addView(separator());
        }
        root.addView(cycle);

        root.addView(text("🃏 ÚLTIMAS 8 CARTAS JUGADAS",
                18, WHITE, true));

        LinearLayout history = panel();
        history.addView(text(
                "4 → 4 → 3 → 1 → 4 → 1 → 3 → 4",
                16, BLUE, true));
        history.addView(text(
                "MÁS RECIENTE                         MÁS ANTIGUA",
                11, MUTED, false));
        root.addView(history);

        TextView footer = text(
                "CLASHGENIUS · ASISTENTE COMPETITIVO",
                11, MUTED, true);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scroll);
    }

    private LinearLayout panel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.setBackground(shape(PANEL, BLUE, 2, 16));
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, -2);
        params.setMargins(0, dp(10), 0, dp(12));
        box.setLayoutParams(params);
        return box;
    }

    private LinearLayout card(String value) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(shape(
                Color.rgb(20, 43, 82), BLUE, 1, 10));
        TextView label = text(value, 15, WHITE, true);
        label.setGravity(Gravity.CENTER);
        box.addView(label);
        LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams) box.getLayoutParams();
        return box;
    }

    private TextView text(String value, int size,
                          int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null,
                bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private View separator() {
        View v = new View(this);
        v.setBackgroundColor(Color.rgb(38, 65, 105));
        v.setLayoutParams(new LinearLayout.LayoutParams(
                -1, dp(1)));
        return v;
    }

    private GradientDrawable shape(
            int color, int stroke, int width, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(width), stroke);
        return d;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }
}
