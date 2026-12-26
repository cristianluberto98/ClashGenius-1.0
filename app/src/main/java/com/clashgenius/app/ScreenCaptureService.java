
package com.clashgenius.app;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.Context;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.SystemClock;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.WindowManager;

import java.nio.ByteBuffer;

public class ScreenCaptureService extends Service {

    public static final String ACTION_START =
            "com.clashgenius.app.START_CAPTURE";

    public static final String ACTION_STOP =
            "com.clashgenius.app.STOP_CAPTURE";

    public static final String ACTION_STATUS =
            "com.clashgenius.app.CAPTURE_STATUS";

    public static final String EXTRA_RESULT_CODE = "result_code";
    public static final String EXTRA_RESULT_DATA = "result_data";
    public static final String EXTRA_STATUS = "capture_status";
    public static final String EXTRA_FRAMES = "capture_frames";

    private static final String TAG = "ClashGeniusCapture";
    private static final String CHANNEL_ID = "clashgenius_capture";

    private static final long FRAME_INTERVAL_MS = 200;
    private static final int ANALYSIS_WIDTH = 416;

    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;

    private HandlerThread captureThread;
    private Handler captureHandler;

    private long lastProcessedAt = 0;
    private long lastLogAt = 0;
    private int processedFrames = 0;
    private int totalFrames = 0;

    private boolean captureStarted = false;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) {
            sendStatus("error", 0);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_STOP.equals(intent.getAction())) {
            sendStatus("stopped", 0);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!ACTION_START.equals(intent.getAction())) {
            sendStatus("error", 0);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (projection != null) {
            sendStatus("active", totalFrames);
            return START_NOT_STICKY;
        }

        int resultCode = intent.getIntExtra(
                EXTRA_RESULT_CODE, 0);

        Intent resultData;

        if (Build.VERSION.SDK_INT >= 33) {
            resultData = intent.getParcelableExtra(
                    EXTRA_RESULT_DATA, Intent.class);
        } else {
            resultData = intent.getParcelableExtra(
                    EXTRA_RESULT_DATA);
        }

        if (resultData == null) {
            Log.e(TAG, "Falta autorización de captura");
            sendStatus("error", 0);
            stopSelf();
            return START_NOT_STICKY;
        }

        try {
            startForegroundServiceNotification();
            sendStatus("starting", 0);
            startCapture(resultCode, resultData);

        } catch (Exception e) {
            Log.e(TAG, "Error iniciando captura", e);
            sendStatus("error", 0);
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    private void startForegroundServiceNotification() {

        Notification notification = buildNotification();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                    1001,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            );
        } else {
            startForeground(1001, notification);
        }
    }

    private void startCapture(int resultCode, Intent resultData) {

        MediaProjectionManager manager =
                (MediaProjectionManager)
                        getSystemService(Context.MEDIA_PROJECTION_SERVICE);

        if (manager == null) {
            throw new IllegalStateException(
                    "MediaProjectionManager no disponible");
        }

        projection = manager.getMediaProjection(
                resultCode, resultData);

        if (projection == null) {
            throw new IllegalStateException(
                    "Android no concedió MediaProjection");
        }

        projection.registerCallback(
                new MediaProjection.Callback() {
                    @Override
                    public void onStop() {
                        Log.i(TAG, "Captura detenida por Android");
                        sendStatus("stopped", totalFrames);
                        stopSelf();
                    }
                },
                new Handler(getMainLooper())
        );

        DisplayMetrics metrics = new DisplayMetrics();

        WindowManager windowManager =
                (WindowManager) getSystemService(WINDOW_SERVICE);

        if (windowManager == null) {
            throw new IllegalStateException(
                    "WindowManager no disponible");
        }

        if (Build.VERSION.SDK_INT >= 30) {

            android.view.WindowMetrics windowMetrics =
                    windowManager.getMaximumWindowMetrics();

            metrics = getResources().getDisplayMetrics();

            metrics.widthPixels =
                    windowMetrics.getBounds().width();

            metrics.heightPixels =
                    windowMetrics.getBounds().height();

        } else {
            windowManager.getDefaultDisplay()
                    .getRealMetrics(metrics);
        }

        int width = metrics.widthPixels;
        int height = metrics.heightPixels;
        int density = metrics.densityDpi;

        if (width <= 0 || height <= 0) {
            throw new IllegalStateException(
                    "Dimensiones de pantalla inválidas");
        }

        captureThread = new HandlerThread(
                "ClashGeniusCaptureThread");

        captureThread.start();

        captureHandler = new Handler(
                captureThread.getLooper());

        lastProcessedAt = 0;
        lastLogAt = SystemClock.elapsedRealtime();
        processedFrames = 0;
        totalFrames = 0;

        imageReader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                2
        );

        imageReader.setOnImageAvailableListener(reader -> {

            Image image = null;

            try {
                image = reader.acquireLatestImage();

                if (image == null) {
                    return;
                }

                long now = SystemClock.elapsedRealtime();

                if (now - lastProcessedAt < FRAME_INTERVAL_MS) {
                    return;
                }

                lastProcessedAt = now;

                processImage(image);

            } catch (Exception e) {
                Log.e(TAG, "Error procesando fotograma", e);

            } finally {
                if (image != null) {
                    image.close();
                }
            }

        }, captureHandler);

        virtualDisplay = projection.createVirtualDisplay(
                "ClashGeniusScreen",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.getSurface(),
                null,
                captureHandler
        );

        if (virtualDisplay == null) {
            throw new IllegalStateException(
                    "No se pudo crear VirtualDisplay");
        }

        captureStarted = true;

        Log.i(TAG,
                "CAPTURA CONTINUA INICIADA: "
                        + width + "x" + height);

        sendStatus("active", 0);

        Log.i(TAG, "Frecuencia objetivo: 5 FPS");
    }

    private void processImage(Image image) {

        Bitmap paddedBitmap = null;
        Bitmap croppedBitmap = null;
        Bitmap analysisBitmap = null;

        try {
            Image.Plane[] planes = image.getPlanes();

            if (planes == null || planes.length == 0) {
                return;
            }

            Image.Plane plane = planes[0];

            ByteBuffer buffer = plane.getBuffer();
            buffer.rewind();

            int width = image.getWidth();
            int height = image.getHeight();

            int pixelStride = plane.getPixelStride();
            int rowStride = plane.getRowStride();

            int paddedWidth = rowStride / pixelStride;

            paddedBitmap = Bitmap.createBitmap(
                    paddedWidth,
                    height,
                    Bitmap.Config.ARGB_8888
            );

            paddedBitmap.copyPixelsFromBuffer(buffer);

            croppedBitmap = Bitmap.createBitmap(
                    paddedBitmap,
                    0,
                    0,
                    width,
                    height
            );

            if (croppedBitmap != paddedBitmap) {
                paddedBitmap.recycle();
                paddedBitmap = null;
            }

            int targetHeight = Math.max(
                    1,
                    (int) ((float) height * ANALYSIS_WIDTH / width)
            );

            analysisBitmap = Bitmap.createScaledBitmap(
                    croppedBitmap,
                    ANALYSIS_WIDTH,
                    targetHeight,
                    true
            );

            if (analysisBitmap != croppedBitmap) {
                croppedBitmap.recycle();
                croppedBitmap = null;
            }

            processedFrames++;
            totalFrames++;

            analyzeFrame(analysisBitmap);

            long now = SystemClock.elapsedRealtime();

            if (now - lastLogAt >= 1000) {

                Log.i(TAG,
                        "PROCESAMIENTO EN VIVO: "
                                + processedFrames
                                + " FPS aproximados. Total: "
                                + totalFrames);

                sendStatus("active", totalFrames);

                processedFrames = 0;
                lastLogAt = now;
            }

        } catch (Exception e) {
            Log.e(TAG, "Error convirtiendo fotograma", e);

        } finally {

            if (analysisBitmap != null) {
                analysisBitmap.recycle();
            }

            if (croppedBitmap != null &&
                    croppedBitmap != analysisBitmap) {
                croppedBitmap.recycle();
            }

            if (paddedBitmap != null &&
                    paddedBitmap != croppedBitmap &&
                    paddedBitmap != analysisBitmap) {
                paddedBitmap.recycle();
            }
        }
    }

    private void analyzeFrame(Bitmap frame) {

        // Próxima etapa:
        // Conectar reconocimiento de cartas,
        // análisis del campo de batalla
        // y seguimiento del elixir rival.

    }

    private void sendStatus(String status, int frames) {

        Intent intent = new Intent(ACTION_STATUS);

        intent.setPackage(getPackageName());

        intent.putExtra(EXTRA_STATUS, status);
        intent.putExtra(EXTRA_FRAMES, frames);

        sendBroadcast(intent);

        Log.i(TAG,
                "Estado de captura: " + status
                        + " | Fotogramas: " + frames);
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Captura ClashGenius",
                            NotificationManager.IMPORTANCE_LOW
                    );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification() {

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        return builder
                .setContentTitle("ClashGenius activo")
                .setContentText("Analizando pantalla en tiempo real")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        releaseCapture();
        sendStatus("stopped", totalFrames);
        super.onDestroy();
    }

    private void releaseCapture() {

        captureStarted = false;

        if (virtualDisplay != null) {
            virtualDisplay.release();
            virtualDisplay = null;
        }

        if (imageReader != null) {
            imageReader.setOnImageAvailableListener(null, null);
            imageReader.close();
            imageReader = null;
        }

        if (projection != null) {
            MediaProjection oldProjection = projection;
            projection = null;
            oldProjection.stop();
        }

        if (captureThread != null) {
            captureThread.quitSafely();
            captureThread = null;
        }

        captureHandler = null;

        Log.i(TAG, "Recursos de captura liberados");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
