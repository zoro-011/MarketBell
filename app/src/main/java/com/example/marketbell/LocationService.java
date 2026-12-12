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
    private static final int STATUS_NOTIFICATION_ID = 10;
    private static final int REMINDER_NOTIFICATION_ID = 11;
    static final String STOP = "STOP_RING";
    static final String REMIND_ITEM = "REMIND_ITEM";
    static final String TEST_ALERT = "TEST_ALERT";
    private static final long MIN_LOOKUP_GAP_MS = 60_000L;
    private static final long SAME_AREA_GAP_MS = 180_000L;
    private static final long SHOP_ALERT_COOLDOWN_MS = 60 * 60_000L;
    private static final float HOME_RADIUS_METERS = 150f;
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
        @Override public void onLocationChanged(Location location) { onLocation(location); }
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
        String action = intent == null ? null : intent.getAction();
        if (STOP.equals(action)) {
            stopSound();
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(REMINDER_NOTIFICATION_ID);
            notifyStatus("Reminder dismissed", "Your shopping list is still saved.", false, null);
            return START_STICKY;
        }
        if (REMIND_ITEM.equals(action)) {
            String itemJson = intent.getStringExtra("reminder_item");
            String name = "your shopping item";
            JSONArray oneItem = new JSONArray();
            try {
                JSONObject item = new JSONObject(itemJson == null ? "{}" : itemJson);
                name = item.optString("name", name);
                oneItem.put(item);
            } catch (Exception ignored) {}
            String body = "Remember to buy: " + name;
            startForeground(STATUS_NOTIFICATION_ID, build("MarketBell is on", "Watching for your Home departure.", false, null));
            startSound();
            notifyStatus("Five-minute reminder", body, true, oneItem.toString());
            return START_STICKY;
        }
        if (TEST_ALERT.equals(action)) {
            String itemsJson = intent.getStringExtra("items_json");
            String body = "This is a test alert. Your shopping list was not changed.";
            startForeground(STATUS_NOTIFICATION_ID, build("MarketBell test is ready", "Test alert scheduled.", false, null));
            startSound();
            notifyStatus("Test call alert", body, true, itemsJson);
            return START_STICKY;
        }

        startForeground(STATUS_NOTIFICATION_ID, build("MarketBell is on", "Watching for your Home departure.", false, null));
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
                if (last != null) onLocation(last);
            } catch (Exception ignored) {}
        }
        return START_STICKY;
    }

    private void onLocation(Location location) {
        boolean insideHome = checkHomeDeparture(location);
        if (!insideHome) checkNearbyShops(location);
    }

    private boolean checkHomeDeparture(Location location) {
        android.content.SharedPreferences home = getSharedPreferences("marketbell_home", MODE_PRIVATE);
        if (!home.getBoolean("has_home", false)) return false;
        double homeLat = home.getFloat("home_lat", 0f);
        double homeLon = home.getFloat("home_lon", 0f);
        float[] distance = new float[1];
        Location.distanceBetween(location.getLatitude(), location.getLongitude(), homeLat, homeLon, distance);
        boolean inside = distance[0] <= HOME_RADIUS_METERS;
        boolean wasHome = home.getBoolean("was_home", false);
        if (inside) {
            if (!wasHome) home.edit().putBoolean("was_home", true).apply();
        } else if (wasHome) {
            home.edit().putBoolean("was_home", false).apply();
            fireReminder("Leaving Home", "You’re heading out. Remember your list.");
        }
        return inside;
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
                        maybeShopAlert();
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
            try (OutputStream output = connection.getOutputStream()) { output.write(body); }
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return false;
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int read;
                while ((read = input.read(buffer)) != -1 && output.size() < 1_000_000) output.write(buffer, 0, read);
                JSONArray elements = new JSONObject(output.toString("UTF-8")).optJSONArray("elements");
                return elements != null && elements.length() > 0;
            }
        } catch (Exception ignored) {
            return false;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void maybeShopAlert() {
        long lastAlert = getSharedPreferences("marketbell_alerts", MODE_PRIVATE).getLong("last_shop_alert", 0L);
        if (System.currentTimeMillis() - lastAlert < SHOP_ALERT_COOLDOWN_MS) return;
        getSharedPreferences("marketbell_alerts", MODE_PRIVATE).edit().putLong("last_shop_alert", System.currentTimeMillis()).apply();
        fireReminder("You’re near a shop", "Remember the things on your list.");
    }

    private void fireReminder(String title, String body) {
        JSONArray items = Store.get(this);
        if (items.length() == 0) return;
        startSound();
        notifyStatus(title, body, true, items.toString());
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

    private Notification build(String title, String body, boolean alarm, String itemsJson) {
        Intent content;
        PendingIntent contentIntent;
        if (alarm) {
            content = new Intent(this, AlertActivity.class)
                    .putExtra("body", body)
                    .putExtra("items_json", itemsJson)
                    .putExtra("test_mode", title.startsWith("Test "))
                    .putExtra("stop_ringing_on_close", true);
            contentIntent = PendingIntent.getActivity(this, 1, content,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        } else {
            content = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            contentIntent = PendingIntent.getActivity(this, 0, content,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        }
        Notification.Builder builder = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(alarm ? Notification.CATEGORY_ALARM : Notification.CATEGORY_SERVICE)
                .setOngoing(!alarm)
                .setContentIntent(contentIntent)
                .setAutoCancel(false);
        if (alarm) {
            Intent stop = new Intent(this, LocationService.class).setAction(STOP);
            PendingIntent stopIntent = PendingIntent.getService(this, 2, stop,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            builder.addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause, "Stop ringing", stopIntent).build())
                    .setFullScreenIntent(contentIntent, true)
                    .setSound(null)
                    .setVibrate(new long[]{0, 500, 250, 500});
        }
        return builder.build();
    }
    private void notifyStatus(String title, String body, boolean alarm, String itemsJson) {
        int notificationId = alarm ? REMINDER_NOTIFICATION_ID : STATUS_NOTIFICATION_ID;
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(notificationId, build(title, body, alarm, itemsJson));
    }

    @Override public void onDestroy() {
        stopSound();
        try { manager.removeUpdates(listener); } catch (Exception ignored) {}
        lookupExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
