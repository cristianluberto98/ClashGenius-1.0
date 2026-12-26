
package com.clashgenius.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.projection.MediaProjectionManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {

    private List<Card> cardCatalog;

    private static final int REQUEST_CAPTURE = 1001;

    private MediaProjectionManager projectionManager;

    private TextView captureStatus;
    private TextView downloadStatus;

    private Button downloadButton;
    private Button captureButton;

    private boolean captureActive = false;
    private boolean receiverRegistered = false;

    private final int BG = Color.rgb(7, 15, 34);
    private final int PANEL = Color.rgb(12, 27, 57);
    private final int BLUE = Color.rgb(42, 164, 255);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(174, 195, 224);
    private final int PINK = Color.rgb(235, 65, 235);

    private final BroadcastReceiver captureReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {

                    if (!ScreenCaptureService.ACTION_STATUS.equals(
                            intent.getAction())) {
                        return;
                    }

                    String status = intent.getStringExtra(
                            ScreenCaptureService.EXTRA_STATUS);

                    int frames = intent.getIntExtra(
                            ScreenCaptureService.EXTRA_FRAMES, 0);

                    updateCaptureStatus(status, frames);
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        projectionManager = (MediaProjectionManager)
                getSystemService(MEDIA_PROJECTION_SERVICE);

        try {
            cardCatalog = CardCatalog.load(this);

            android.util.Log.i("ClashGenius",
                    "Cartas cargadas: " + cardCatalog.size());

        } catch (Exception e) {
            android.util.Log.e("ClashGenius",
                    "Error al cargar el catálogo", e);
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

            view.setPadding(
                    dp(12),
                    dp(12) + top,
                    dp(12),
                    dp(20)
            );

            return insets;
        });

        scroll.addView(root);

        root.addView(text(
                "♛ CLASHGENIUS 1.0",
                27, BLUE, true
        ));

        root.addView(text(
                "ASISTENTE INTELIGENTE DE CLASH ROYALE",
                11, MUTED, true
        ));

        // BOTÓN DE CAPTURA

        captureButton = new Button(this);
        captureButton.setText("INICIAR CAPTURA");
        captureButton.setTextColor(WHITE);
        captureButton.setTextSize(16);
        captureButton.setTypeface(null, Typeface.BOLD);
        captureButton.setAllCaps(false);

        captureButton.setBackground(
                shape(Color.rgb(15, 105, 190), BLUE, 2, 12)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(-1, dp(55));

        buttonParams.setMargins(0, dp(16), 0, dp(5));

        root.addView(captureButton, buttonParams);

        captureStatus = text(
                "Captura de pantalla: desactivada",
                13, MUTED, true
        );

        captureStatus.setGravity(Gravity.CENTER);
        root.addView(captureStatus);

        captureButton.setOnClickListener(v -> {

            if (captureActive) {
                stopCapture();
            } else {
                requestCapture();
            }
        });

        // BOTÓN DE DESCARGA DE IMÁGENES

        downloadButton = new Button(this);
        downloadButton.setText("DESCARGAR IMÁGENES");
        downloadButton.setTextColor(WHITE);
        downloadButton.setTextSize(15);
        downloadButton.setTypeface(null, Typeface.BOLD);
        downloadButton.setAllCaps(false);

        downloadButton.setBackground(
                shape(Color.rgb(35, 75, 130), BLUE, 2, 12)
        );

        LinearLayout.LayoutParams downloadParams =
                new LinearLayout.LayoutParams(-1, dp(50));

        downloadParams.setMargins(0, dp(8), 0, dp(5));

        root.addView(downloadButton, downloadParams);

        downloadStatus = text(
                "Imágenes: pendientes de descarga",
                13, MUTED, true
        );

        downloadStatus.setGravity(Gravity.CENTER);
        root.addView(downloadStatus);

        downloadButton.setOnClickListener(v -> downloadImages());

        // PANEL DE ELIXIR

        LinearLayout elixir = panel();

        elixir.addView(text(
                "💧 ELIXIR DEL RIVAL (APROX.)",
                17, WHITE, true
        ));

        elixir.addView(text(
                "6.5 / 10",
                34, PINK, true
        ));

        elixir.addView(text(
                "■■■■■■■■□□",
                23, PINK, true
        ));

        elixir.addView(text(
                "⚔ Fase: Normal     x2 en: 1:00",
                14, WHITE, true
        ));

        elixir.addView(text(
                "◷ Tiempo de partida: 0:42",
                14, MUTED, false
        ));

        root.addView(elixir);

        // MAZO DEL RIVAL

        root.addView(text(
                "👑 MAZO DEL RIVAL  ·  8 / 8",
                19, WHITE, true
        ));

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

            line.addView(
                    card(cards[i]),
                    new LinearLayout.LayoutParams(0, dp(112), 1)
            );

            line.addView(
                    card(cards[i + 1]),
                    new LinearLayout.LayoutParams(0, dp(112), 1)
            );

            deck.addView(line);
        }

        root.addView(deck);

        // CICLO DEL RIVAL

        root.addView(text(
                "🔄 CICLO DEL RIVAL",
                19, WHITE, true
        ));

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

            TextView name = text(
                    names[i], 14, WHITE, true
            );

            line.addView(
                    name,
                    new LinearLayout.LayoutParams(0, dp(35), 1)
            );

            TextView state = text(
                    status[i],
                    12,
                    status[i].equals("Disponible")
                            ? Color.rgb(80, 230, 130)
                            : Color.rgb(255, 205, 65),
                    true
            );

            line.addView(state);
            cycle.addView(line);
            cycle.addView(separator());
        }

        root.addView(cycle);

        // HISTORIAL

        root.addView(text(
                "🃏 ÚLTIMAS 8 CARTAS JUGADAS",
                18, WHITE, true
        ));

        LinearLayout history = panel();

        history.addView(text(
                "4 → 4 → 3 → 1 → 4 → 1 → 3 → 4",
                16, BLUE, true
        ));

        history.addView(text(
                "MÁS RECIENTE                         MÁS ANTIGUA",
                11, MUTED, false
        ));

        root.addView(history);

        TextView footer = text(
                "CLASHGENIUS · ASISTENTE COMPETITIVO",
                11, MUTED, true
        );

        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scroll);
    }

    // REGISTRO DEL RECEPTOR

    @Override
    protected void onStart() {
        super.onStart();

        IntentFilter filter = new IntentFilter(
                ScreenCaptureService.ACTION_STATUS);

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                    captureReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED
            );
        } else {
            registerReceiver(captureReceiver, filter);
        }

        receiverRegistered = true;
    }

    @Override
    protected void onStop() {
        if (receiverRegistered) {
            unregisterReceiver(captureReceiver);
            receiverRegistered = false;
        }

        super.onStop();
    }

    // ACTUALIZAR INTERFAZ

    private void updateCaptureStatus(String status, int frames) {

        if (status == null || captureStatus == null) {
            return;
        }

        runOnUiThread(() -> {

            switch (status) {

                case "starting":
                    captureStatus.setText(
                            "Captura: iniciando..."
                    );
                    break;

                case "active":
                    captureActive = true;

                    captureButton.setText("DETENER CAPTURA");

                    captureStatus.setText(
                            "Captura activa · Fotogramas: " + frames
                    );

                    captureStatus.setTextColor(
                            Color.rgb(80, 230, 130)
                    );
                    break;

                case "stopped":
                    captureActive = false;

                    captureButton.setText("INICIAR CAPTURA");

                    captureStatus.setText(
                            "Captura: detenida"
                    );

                    captureStatus.setTextColor(MUTED);
                    break;

                case "error":
                    captureActive = false;

                    captureButton.setText("INICIAR CAPTURA");

                    captureStatus.setText(
                            "Error al iniciar la captura"
                    );

                    captureStatus.setTextColor(
                            Color.rgb(255, 90, 90)
                    );

                    Toast.makeText(
                            MainActivity.this,
                            "No se pudo iniciar la captura",
                            Toast.LENGTH_LONG
                    ).show();

                    break;
            }
        });
    }

    // SOLICITAR AUTORIZACIÓN

    private void requestCapture() {

        if (projectionManager == null) {

            Toast.makeText(
                    this,
                    "No se pudo iniciar el sistema de captura",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        captureStatus.setText("Esperando autorización de Android...");

        Intent captureIntent =
                projectionManager.createScreenCaptureIntent();

        startActivityForResult(
                captureIntent,
                REQUEST_CAPTURE
        );
    }

    // RECIBIR AUTORIZACIÓN

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQUEST_CAPTURE) {
            return;
        }

        if (resultCode != RESULT_OK || data == null) {

            updateCaptureStatus("stopped", 0);

            Toast.makeText(
                    this,
                    "No se autorizó la captura",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent serviceIntent =
                new Intent(this, ScreenCaptureService.class);

        serviceIntent.setAction(
                ScreenCaptureService.ACTION_START
        );

        serviceIntent.putExtra(
                ScreenCaptureService.EXTRA_RESULT_CODE,
                resultCode
        );

        serviceIntent.putExtra(
                ScreenCaptureService.EXTRA_RESULT_DATA,
                data
        );

        try {

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }

            captureStatus.setText("Captura: iniciando...");

            Toast.makeText(
                    this,
                    "Autorización recibida",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {

            android.util.Log.e(
                    "ClashGenius",
                    "Error iniciando servicio",
                    e
            );

            updateCaptureStatus("error", 0);
        }
    }

    // DETENER CAPTURA

    private void stopCapture() {

        Intent stopIntent =
                new Intent(this, ScreenCaptureService.class);

        stopIntent.setAction(
                ScreenCaptureService.ACTION_STOP
        );

        try {
            startService(stopIntent);

            captureStatus.setText("Deteniendo captura...");

        } catch (Exception e) {

            android.util.Log.e(
                    "ClashGenius",
                    "Error deteniendo captura",
                    e
            );

            Toast.makeText(
                    this,
                    "No se pudo detener la captura",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // DESCARGAR IMÁGENES

    private void downloadImages() {

        if (cardCatalog == null || cardCatalog.isEmpty()) {

            Toast.makeText(
                    this,
                    "No se pudo cargar el catálogo",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        downloadButton.setEnabled(false);
        downloadStatus.setText("Preparando imágenes...");

        CardImageDownloader.downloadAll(
                this,
                cardCatalog,
                new CardImageDownloader.Listener() {

                    @Override
                    public void onProgress(int current, int total) {

                        runOnUiThread(() ->
                                downloadStatus.setText(
                                        "Imágenes procesadas: "
                                                + current + " / " + total
                                )
                        );
                    }

                    @Override
                    public void onComplete(
                            int downloaded,
                            int failed) {

                        runOnUiThread(() -> {

                            downloadButton.setEnabled(true);

                            downloadStatus.setText(
                                    "Correctas: " + downloaded
                                            + " | Fallidas: " + failed
                            );

                            Toast.makeText(
                                    MainActivity.this,
                                    "Descarga finalizada",
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }
                }
        );
    }

    // CREAR PANEL

    private LinearLayout panel() {

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        box.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        box.setBackground(
                shape(PANEL, BLUE, 2, 16)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(
                0, dp(10), 0, dp(12)
        );

        box.setLayoutParams(params);

        return box;
    }

    // TARJETA VISUAL

    private LinearLayout card(String value) {

        LinearLayout box = new LinearLayout(this);

        box.setGravity(Gravity.CENTER);
        box.setOrientation(LinearLayout.VERTICAL);

        box.setBackground(
                shape(
                        Color.rgb(20, 43, 82),
                        BLUE,
                        1,
                        10
                )
        );

        TextView label = text(
                value, 15, WHITE, true
        );

        label.setGravity(Gravity.CENTER);
        box.addView(label);

        return box;
    }

    // TEXTO

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView t = new TextView(this);

        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);

        t.setTypeface(
                null,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );

        t.setGravity(Gravity.CENTER_VERTICAL);

        return t;
    }

    // SEPARADOR

    private View separator() {

        View v = new View(this);

        v.setBackgroundColor(
                Color.rgb(38, 65, 105)
        );

        v.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, dp(1)
                )
        );

        return v;
    }

    // DISEÑO DE BORDES

    private GradientDrawable shape(
            int color,
            int stroke,
            int width,
            int radius) {

        GradientDrawable d = new GradientDrawable();

        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(width), stroke);

        return d;
    }

    // CONVERSIÓN DP

    private int dp(int value) {

        return (int) (
                value *
                        getResources()
                                .getDisplayMetrics()
                                .density + 0.5f
        );
    }
}
