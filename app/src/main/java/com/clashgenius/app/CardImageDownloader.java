
package com.clashgenius.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CardImageDownloader {

    private static final String TAG = "ClashGeniusImages";
    private static final int TIMEOUT = 15000;
    private static final int MAX_SIZE = 5 * 1024 * 1024;

    private static final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private static final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    public interface Listener {
        void onProgress(int downloaded, int total);
        void onComplete(int downloaded, int failed);
    }

    public static void downloadAll(
            Context context,
            List<Card> cards,
            Listener listener) {

        Context appContext = context.getApplicationContext();

        executor.execute(() -> {

            File directory = new File(
                    appContext.getFilesDir(),
                    "card_images"
            );

            if (!directory.exists() && !directory.mkdirs()) {
                Log.e(TAG, "No se pudo crear la carpeta");
                notifyComplete(listener, 0, cards.size());
                return;
            }

            int downloaded = 0;
            int failed = 0;
            int total = cards.size();

            for (Card card : cards) {

                File destination = new File(
                        directory,
                        card.getId() + ".png"
                );

                if (destination.exists() &&
                        destination.length() > 0) {
                    downloaded++;
                    notifyProgress(listener, downloaded, total);
                    continue;
                }

                if (downloadCard(card, destination)) {
                    downloaded++;
                } else {
                    failed++;
                }

                notifyProgress(listener, downloaded, total);
            }

            Log.i(TAG,
                    "Descarga finalizada. Correctas: "
                            + downloaded + " Fallidas: " + failed);

            notifyComplete(listener, downloaded, failed);
        });
    }

    private static boolean downloadCard(
            Card card,
            File destination) {

        String imageUrl = card.getImage();

        if (imageUrl == null ||
                !imageUrl.startsWith("https://")) {
            return false;
        }

        File temporary = new File(
                destination.getAbsolutePath() + ".tmp"
        );

        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection)
                    new URL(imageUrl).openConnection();

            connection.setConnectTimeout(TIMEOUT);
            connection.setReadTimeout(TIMEOUT);
            connection.setRequestMethod("GET");
            connection.setRequestProperty(
                    "User-Agent", "ClashGenius/1.0"
            );

            int response = connection.getResponseCode();

            if (response != HttpURLConnection.HTTP_OK) {
                return false;
            }

            int size = connection.getContentLength();

            if (size > MAX_SIZE) {
                return false;
            }

            try (InputStream input =
                         connection.getInputStream();
                 FileOutputStream output =
                         new FileOutputStream(temporary)) {

                byte[] buffer = new byte[8192];
                int count;
                int totalBytes = 0;

                while ((count = input.read(buffer)) != -1) {
                    totalBytes += count;

                    if (totalBytes > MAX_SIZE) {
                        return false;
                    }

                    output.write(buffer, 0, count);
                }
            }

            if (!temporary.exists() ||
                    temporary.length() == 0) {
                return false;
            }

            if (destination.exists()) {
                destination.delete();
            }

            if (!temporary.renameTo(destination)) {
                return false;
            }

            return true;

        } catch (Exception e) {
            Log.e(TAG,
                    "Error descargando " + card.getName(), e);
            return false;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }

            if (temporary.exists()) {
                temporary.delete();
            }
        }
    }

    private static void notifyProgress(
            Listener listener, int current, int total) {

        if (listener != null) {
            mainHandler.post(() ->
                    listener.onProgress(current, total));
        }
    }

    private static void notifyComplete(
            Listener listener, int downloaded, int failed) {

        if (listener != null) {
            mainHandler.post(() ->
                    listener.onComplete(downloaded, failed));
        }
    }
}
