package com.example.marketbell;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.media.*;
import android.net.Uri;
import android.os.*;

import org.json.*;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocationService extends Service {
    static final String CHANNEL = "marketbell_alerts";
    static final String STOP = "STOP_RING";
    private static final long MIN_LOOKUP_GAP_MS = 60_000L;
    private static final long SAME_AREA_GAP_MS = 180_000L;
    private static final long ALERT_COOLDOWN_MS = 60 * 60_000L;
    private static final String OVERPASS_URL = "https://overpass-api.de/api/interpreter";

    private LocationManager manager;
    private MediaPlayer player;
    private final ExecutorService lookupExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private long lastLookupAt;
    private Location lastLookupLocation;
    private boolean lookupRunning;
    private boolean wasNearShop;

    private final LocationListener listener = new LocationListener() {
        @Override public void onLocationChanged(Location location) { checkNearbyShops(location); }
    };

    @Override public void onCreate() {
        super.onCreate();
        manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        createChannel();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "MarketBell reminders", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Background status and ringing shopping reminders");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            channel.enableVibration(true);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSound();
            notifyStatus("Reminder dismissed", "Your shopping list is still saved.", false);
            return START_STICKY;
        }

        startForeground(10, build("MarketBell is on", "Checking for nearby mapped shops.", false));
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            try {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 30_000L, 0f, listener, Looper.getMainLooper());
            } catch (Exception ignored) {}
            try {
                manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 30_000L, 0f, listener, Looper.getMainLooper());
            } catch (Exception ignored) {}
            try {
                Location last = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (last == null) last = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (last != null) checkNearbyShops(last);
            } catch (Exception ignored) {}
        }
        return START_STICKY;
    }

    private void checkNearbyShops(Location location) {
        if (Store.get(this).length() == 0 || lookupRunning) return;
        long now = System.currentTimeMillis();
        if (now - lastLookupAt < MIN_LOOKUP_GAP_MS) return;
        if (lastLookupLocation != null && lastLookupLocation.distanceTo(location) < 80f
                && now - lastLookupAt < SAME_AREA_GAP_MS) return;

        lastLookupAt = now;
        lastLookupLocation = new Location(location);
        lookupRunning = true;
        final double latitude = location.getLatitude();
        final double longitude = location.getLongitude();
        lookupExecutor.execute(() -> {
            boolean found = queryOpenStreetMap(latitude, longitude);
            mainHandler.post(() -> {
                lookupRunning = false;
                if (found) {
                    if (!wasNearShop) {
                        wasNearShop = true;
                        maybeAlert();
                    }
                } else {
                    wasNearShop = false;
                }
            });
        });
    }

    private boolean queryOpenStreetMap(double latitude, double longitude) {
        HttpURLConnection connection = null;
        try {
            String point = String.format(Locale.US, "%.6f,%.6f", latitude, longitude);
            String query = "[out:json][timeout:12];"
                    + "(nwr(around:150," + point + ")[shop];"
                    + "nwr(around:150," + point + ")[amenity~\"^(marketplace|pharmacy)$\"];);out center;";
            byte[] body = ("data=" + URLEncoder.encode(query, "UTF-8")).getBytes(StandardCharsets.UTF_8);
            connection = (HttpURLConnection) new URL(OVERPASS_URL).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(15_000);
            connection.setRequestProperty("User-Agent", "MarketBell Android shopping reminder");
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            connection.setDoOutput(true);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return false;
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int read;
                while ((read = input.read(buffer)) != -1 && output.size() < 1_000_000) output.write(buffer, 0, read);
                JSONObject response = new JSONObject(output.toString("UTF-8"));
                JSONArray elements = response.optJSONArray("elements");
                return elements != null && elements.length() > 0;
            }
        } catch (Exception ignored) {
            return false;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void maybeAlert() {
        long now = System.currentTimeMillis();
        android.content.SharedPreferences prefs = getSharedPreferences("marketbell_alerts", MODE_PRIVATE);
        long lastAlert = prefs.getLong("last_shop_alert", 0L);
        if (now - lastAlert < ALERT_COOLDOWN_MS) return;

        JSONArray items = Store.get(this);
        if (items.length() == 0) return;
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String name = item.optString("name", "").trim();
            if (name.isEmpty()) continue;
            if (names.length() > 0) names.append(", ");
            names.append(name);
        }
        if (names.length() == 0) return;
        prefs.edit().putLong("last_shop_alert", now).apply();
        startSound();
        notifyStatus("You’re near a shop", "Remember to buy: " + names, true);
    }

    private void startSound() {
        try {
            if (player != null && player.isPlaying()) return;
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            player = new MediaPlayer();
            player.setDataSource(this, uri);
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Exception ignored) {}
    }

    private void stopSound() {
        try {
            if (player != null) {
                player.stop();
                player.release();
                player = null;
            }
        } catch (Exception ignored) {}
    }

    private Notification build(String title, String body, boolean alarm) {
        Intent fullScreen = new Intent(this, AlertActivity.class).putExtra("body", body);
        PendingIntent fullScreenIntent = PendingIntent.getActivity(this, 1, fullScreen,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, LocationService.class).setAction(STOP);
        PendingIntent stopIntent = PendingIntent.getService(this, 2, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(alarm ? Notification.CATEGORY_ALARM : Notification.CATEGORY_SERVICE)
                .setOngoing(!alarm)
                .setContentIntent(fullScreenIntent)
                .setAutoCancel(false)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause, "Stop ringing", stopIntent).build());
        if (alarm) builder.setFullScreenIntent(fullScreenIntent, true).setSound(null).setVibrate(new long[]{0, 500, 250, 500});
        return builder.build();
    }

    private void notifyStatus(String title, String body, boolean alarm) {
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(10, build(title, body, alarm));
    }

    @Override public void onDestroy() {
        stopSound();
        try { manager.removeUpdates(listener); } catch (Exception ignored) {}
        lookupExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}