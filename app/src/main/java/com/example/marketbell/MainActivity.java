package com.example.marketbell;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PERMISSION_REQUEST = 10;
    private EditText product;
    private TextView status;
    private TextView homeStatus;
    private Button homeButton;
    private TextView manualHomeButton;
    private LinearLayout list;
    private TextView count;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (strokeColor != 0) drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button actionButton(String value, boolean primary) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(primary ? Color.WHITE : Color.rgb(22, 79, 64));
        button.setBackground(shape(primary ? Color.rgb(22, 105, 82) : Color.rgb(229, 241, 234), 16, 0));
        button.setPadding(dp(16), dp(10), dp(16), dp(10));
        return button;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout.LayoutParams params(int width, int height, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.bottomMargin = dp(bottom);
        return p;
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(247, 249, 246));
        getWindow().setNavigationBarColor(Color.rgb(247, 249, 246));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(247, 249, 246));
        LinearLayout page = column();
        page.setPadding(dp(22), dp(18), dp(22), dp(24));
        scroll.addView(page);

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.mipmap.marketbell_launcher);
        mark.setScaleType(ImageView.ScaleType.CENTER_CROP);
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView brand = label("MarketBell", 24, Color.rgb(20, 63, 52), true);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(0, -2, 1);
        brandParams.leftMargin = dp(12);
        brandRow.addView(brand, brandParams);
        TextView live = label("HOME ALERTS", 10, Color.rgb(22, 105, 82), true);
        live.setPadding(dp(10), dp(8), dp(10), dp(8));
        live.setBackground(shape(Color.rgb(225, 241, 232), 20, 0));
        brandRow.addView(live);
        page.addView(brandRow, params(-1, -2, 24));

        page.addView(label("Never leave home without your list.", 29, Color.rgb(24, 43, 36), true), params(-1, -2, 8));
        TextView subtitle = label("Set your home once. MarketBell rings with your shopping list when you head out.", 15, Color.rgb(94, 111, 102), false);
        subtitle.setLineSpacing(dp(3), 1f);
        page.addView(subtitle, params(-1, -2, 18));

        LinearLayout homeCard = column();
        homeCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        homeCard.setBackground(shape(Color.WHITE, 22, Color.rgb(229, 235, 230)));
        LinearLayout homeHeading = new LinearLayout(this);
        homeHeading.setGravity(Gravity.CENTER_VERTICAL);
        TextView homeIcon = label("⌂", 24, Color.rgb(22, 105, 82), true);
        homeHeading.addView(homeIcon, new LinearLayout.LayoutParams(dp(34), -2));
        homeHeading.addView(label("Your home location", 17, Color.rgb(24, 43, 36), true));
        homeCard.addView(homeHeading, params(-1, -2, 4));
        homeStatus = label("", 13, Color.rgb(94, 111, 102), false);
        homeStatus.setLineSpacing(dp(2), 1f);
        homeCard.addView(homeStatus, params(-1, -2, 10));
        homeButton = actionButton("Set this place as Home", false);
        homeCard.addView(homeButton, new LinearLayout.LayoutParams(-1, dp(48)));
        homeButton.setOnClickListener(v -> saveCurrentLocationAsHome());
        manualHomeButton = label("Enter an address or coordinates instead", 13, Color.rgb(22, 105, 82), true);
        manualHomeButton.setGravity(Gravity.CENTER);
        manualHomeButton.setPadding(0, dp(14), 0, dp(4));
        homeCard.addView(manualHomeButton, new LinearLayout.LayoutParams(-1, -2));
        manualHomeButton.setOnClickListener(v -> setHomeManually());
        page.addView(homeCard, params(-1, -2, 18));

        LinearLayout addCard = column();
        addCard.setPadding(dp(18), dp(18), dp(18), dp(16));
        addCard.setBackground(shape(Color.WHITE, 22, Color.rgb(229, 235, 230)));
        addCard.addView(label("ADD TO YOUR LIST", 11, Color.rgb(94, 111, 102), true), params(-1, -2, 8));
        product = new EditText(this);
        product.setSingleLine(true);
        product.setTextSize(17);
        product.setTextColor(Color.rgb(24, 43, 36));
        product.setHintTextColor(Color.rgb(142, 154, 146));
        product.setHint("What do you need?  e.g. soap");
        product.setPadding(dp(14), 0, dp(14), 0);
        product.setBackground(shape(Color.rgb(247, 249, 246), 13, Color.rgb(229, 235, 230)));
        addCard.addView(product, params(-1, dp(52), 12));
        Button add = actionButton("＋    Add item", true);
        addCard.addView(add, new LinearLayout.LayoutParams(-1, dp(50)));
        add.setOnClickListener(v -> addItem());
        page.addView(addCard, params(-1, -2, 18));

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.setPadding(dp(15), dp(13), dp(15), dp(13));
        statusCard.setBackground(shape(Color.rgb(235, 243, 237), 16, 0));
        TextView statusIcon = label("●", 14, Color.rgb(37, 132, 92), true);
        statusCard.addView(statusIcon, new LinearLayout.LayoutParams(dp(24), -2));
        status = label("Set Home and add products to turn reminders on.", 13, Color.rgb(49, 81, 66), false);
        status.setLineSpacing(dp(2), 1f);
        statusCard.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(statusCard, params(-1, -2, 22));

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView listTitle = label("Your shopping list", 20, Color.rgb(24, 43, 36), true);
        heading.addView(listTitle, new LinearLayout.LayoutParams(0, -2, 1));
        count = label("0 items", 12, Color.rgb(94, 111, 102), false);
        heading.addView(count);
        page.addView(heading, params(-1, -2, 12));

        list = column();
        page.addView(list, params(-1, -2, 18));

        LinearLayout note = column();
        note.setPadding(dp(16), dp(14), dp(16), dp(14));
        note.setBackground(shape(Color.WHITE, 16, Color.rgb(229, 235, 230)));
        note.addView(label("How the alert works", 14, Color.rgb(24, 43, 36), true), params(-1, -2, 5));
        TextView noteText = label("Leave Home and MarketBell opens a call-style reminder. Swipe right for Bought, up for Remind in 5 minutes, or left to skip this trip. Shop checks need internet and OpenStreetMap data.", 12, Color.rgb(94, 111, 102), false);
        noteText.setLineSpacing(dp(2), 1f);
        note.addView(noteText);
        page.addView(note, params(-1, -2, 16));

        Button monitor = actionButton("Turn on home reminders", true);
        page.addView(monitor, new LinearLayout.LayoutParams(-1, dp(54)));
        monitor.setOnClickListener(v -> startMonitoring());

        Button preview = actionButton("Preview call-style screen", false);
        page.addView(preview, params(-1, dp(50), 8));
        preview.setOnClickListener(v -> previewCallScreen());

        Button testAlert = actionButton("Test lock-screen alert (10 sec)", false);
        page.addView(testAlert, params(-1, dp(50), 6));
        testAlert.setOnClickListener(v -> scheduleTestAlert());
        TextView testHint = label("Tap Test, then lock your phone. If it stays unlocked, Android shows a heads-up alert instead.", 12, Color.rgb(94, 111, 102), false);
        testHint.setGravity(Gravity.CENTER);
        page.addView(testHint, new LinearLayout.LayoutParams(-1, -2));

        setContentView(scroll);
        drawItems();
        drawHome();
        showFirstLaunchSetup();
    }

    @Override protected void onResume() {
        super.onResume();
        drawHome();
    }

    private void drawHome() {
        if (homeStatus == null) return;
        android.content.SharedPreferences prefs = getSharedPreferences("marketbell_home", MODE_PRIVATE);
        if (prefs.getBoolean("has_home", false)) {
            String name = prefs.getString("home_label", "Home location");
            homeStatus.setText("Saved: " + name + ". Leave within about 150 m to get your list.");
            homeButton.setText("Update Home to this place");
        } else {
            homeStatus.setText("Not set yet. Stand at home and save this location once.");
            homeButton.setText("Set this place as Home");
        }
    }

    private void saveCurrentLocationAsHome() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestFirstPermissions();
            status.setText("Allow location, then tap Set Home again.");
            return;
        }
        try {
            LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
            Location best = null;
            for (String provider : manager.getProviders(true)) {
                Location candidate = manager.getLastKnownLocation(provider);
                if (candidate != null && (best == null || candidate.getTime() > best.getTime())) best = candidate;
            }
            if (best == null || System.currentTimeMillis() - best.getTime() > 10 * 60_000L || best.getAccuracy() > 300f) {
                status.setText("Could not get a fresh location. Turn on Location and try again outdoors.");
                return;
            }
            saveHomeCoordinates(best.getLatitude(), best.getLongitude(), "Current location", true);
        } catch (SecurityException e) {
            status.setText("Location permission is needed to save Home.");
        }
    }

    private void setHomeManually() {
        LinearLayout form = column();
        form.setPadding(dp(18), dp(8), dp(18), dp(4));
        EditText address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("Address or place name");
        address.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS);
        form.addView(address, new LinearLayout.LayoutParams(-1, dp(52)));
        TextView divider = label("Or enter coordinates", 13, Color.rgb(94, 111, 102), true);
        divider.setPadding(0, dp(8), 0, dp(4));
        form.addView(divider);
        LinearLayout coordinates = new LinearLayout(this);
        EditText latitude = new EditText(this);
        latitude.setSingleLine(true);
        latitude.setHint("Latitude");
        latitude.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText longitude = new EditText(this);
        longitude.setSingleLine(true);
        longitude.setHint("Longitude");
        longitude.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        coordinates.addView(latitude, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams lonParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        lonParams.leftMargin = dp(8);
        coordinates.addView(longitude, lonParams);
        form.addView(coordinates);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Set Home manually")
                .setMessage("Search an address or enter latitude and longitude.")
                .setView(form)
                .setNegativeButton("Cancel", (d, w) -> {})
                .setPositiveButton("Save Home", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String latText = latitude.getText().toString().trim();
            String lonText = longitude.getText().toString().trim();
            if (!latText.isEmpty() || !lonText.isEmpty()) {
                try {
                    if (latText.isEmpty() || lonText.isEmpty()) throw new NumberFormatException();
                    double lat = Double.parseDouble(latText);
                    double lon = Double.parseDouble(lonText);
                    if (lat < -90 || lat > 90 || lon < -180 || lon > 180) throw new NumberFormatException();
                    dialog.dismiss();
                    saveHomeCoordinates(lat, lon, "Manual coordinates", false);
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Enter a valid latitude and longitude.", Toast.LENGTH_LONG).show();
                }
                return;
            }
            String query = address.getText().toString().trim();
            if (query.isEmpty()) {
                address.setError("Enter an address or coordinates");
                return;
            }
            Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            save.setEnabled(false);
            status.setText("Searching for that address…");
            new Thread(() -> {
                List<android.location.Address> matches = null;
                try {
                    Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                    if (Geocoder.isPresent()) matches = geocoder.getFromLocationName(query, 5);
                } catch (Exception ignoredError) {}
                List<android.location.Address> result = matches;
                mainHandler.post(() -> {
                    if (result == null || result.isEmpty()) {
                        save.setEnabled(true);
                        status.setText("Address not found. Try another address or enter coordinates.");
                        return;
                    }
                    dialog.dismiss();
                    String[] choices = new String[result.size()];
                    for (int i = 0; i < result.size(); i++) {
                        android.location.Address match = result.get(i);
                        String line = match.getAddressLine(0);
                        choices[i] = line == null ? (match.getLatitude() + ", " + match.getLongitude()) : line;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Choose the Home location")
                            .setItems(choices, (d, which) -> {
                                android.location.Address selected = result.get(which);
                                saveHomeCoordinates(selected.getLatitude(), selected.getLongitude(), choices[which], false);
                            })
                            .show();
                });
            }).start();
        }));
        dialog.show();
    }

    private void saveHomeCoordinates(double latitude, double longitude, String label, boolean currentlyAtHome) {
        getSharedPreferences("marketbell_home", MODE_PRIVATE).edit()
                .putBoolean("has_home", true)
                .putFloat("home_lat", (float) latitude)
                .putFloat("home_lon", (float) longitude)
                .putString("home_label", label)
                .putBoolean("was_home", currentlyAtHome)
                .apply();
        status.setText("Home saved on this phone. You can update it any time.");
        drawHome();
    }

    private JSONArray sampleItems() {
        JSONArray items = new JSONArray();
        try {
            items.put(new JSONObject().put("id", -1001).put("name", "Soap"));
            items.put(new JSONObject().put("id", -1002).put("name", "Milk"));
            items.put(new JSONObject().put("id", -1003).put("name", "Rice"));
        } catch (Exception ignored) {}
        return items;
    }

    private void previewCallScreen() {
        Intent preview = new Intent(this, AlertActivity.class)
                .putExtra("items_json", sampleItems().toString())
                .putExtra("test_mode", true)
                .putExtra("stop_ringing_on_close", false);
        startActivity(preview);
    }

    private void scheduleTestAlert() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST);
            Toast.makeText(this, "Allow notifications, then tap Test again.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager notifications = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (notifications != null && !notifications.canUseFullScreenIntent()) {
                new AlertDialog.Builder(this)
                        .setTitle("Allow full-screen reminders?")
                        .setMessage("Enable Allow full-screen notifications, return here, then tap Test again.")
                        .setNegativeButton("Cancel", (d, w) -> {})
                        .setPositiveButton("Open settings", (d, w) -> startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, android.net.Uri.parse("package:" + getPackageName()))))
                        .show();
                return;
            }
        }
        Intent test = new Intent(this, LocationService.class).setAction(LocationService.TEST_ALERT);
        test.putExtra("items_json", sampleItems().toString());
        PendingIntent pending = PendingIntent.getForegroundService(this, 90210, test,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        long when = System.currentTimeMillis() + 10_000L;
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
        } catch (SecurityException e) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
        }
        new AlertDialog.Builder(this)
                .setTitle("Test reminder is scheduled")
                .setMessage("Lock your phone now. In about 10 seconds MarketBell will show the test alert. If the phone stays unlocked, Android shows a heads-up notification instead.")
                .setPositiveButton("Got it", (d, w) -> {})
                .show();
    }

    private void addItem() {
        String name = product.getText().toString().trim();
        if (name.isEmpty()) {
            product.setError("Enter a product first");
            return;
        }
        try {
            JSONArray items = Store.get(this);
            JSONObject item = new JSONObject();
            item.put("id", System.currentTimeMillis());
            item.put("name", name);
            item.put("fired", false);
            items.put(item);
            Store.put(this, items);
            product.setText("");
            status.setText("Added. It will be included when you leave Home.");
            drawItems();
        } catch (Exception e) {
            status.setText("Couldn’t save this item. Please try again.");
        }
    }

    private void drawItems() {
        if (list == null) return;
        list.removeAllViews();
        JSONArray items = Store.get(this);
        int total = items.length();
        count.setText(total + (total == 1 ? " item" : " items"));
        if (total == 0) {
            LinearLayout empty = column();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(24), dp(20), dp(24));
            empty.setBackground(shape(Color.WHITE, 18, Color.rgb(229, 235, 230)));
            empty.addView(label("Your list is empty", 16, Color.rgb(41, 61, 51), true));
            TextView hint = label("Add soap, milk, or anything you need.", 13, Color.rgb(111, 126, 116), false);
            hint.setGravity(Gravity.CENTER);
            empty.addView(hint, params(-1, -2, 0));
            list.addView(empty);
            return;
        }
        for (int i = 0; i < total; i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String name = item.optString("name", "Item");
            long id = item.optLong("id");
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(15), dp(11), dp(10), dp(11));
            row.setBackground(shape(Color.WHITE, 16, Color.rgb(229, 235, 230)));
            ImageView icon = new ImageView(this);
            icon.setImageResource(productImageForName(name));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setPadding(dp(3), dp(3), dp(3), dp(3));
            icon.setBackground(shape(Color.rgb(247, 249, 246), 13, 0));
            row.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));
            TextView text = label(name, 17, Color.rgb(36, 54, 45), true);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0, -2, 1);
            nameParams.leftMargin = dp(12);
            row.addView(text, nameParams);
            TextView remove = label("Remove", 12, Color.rgb(119, 83, 71), true);
            remove.setGravity(Gravity.CENTER);
            remove.setPadding(dp(12), dp(10), dp(12), dp(10));
            remove.setBackground(shape(Color.rgb(249, 241, 237), 12, 0));
            row.addView(remove);
            remove.setOnClickListener(v -> removeItem(id));
            list.addView(row, params(-1, -2, 9));
        }
    }

    private int productImageForName(String rawName) {
        String name = rawName.toLowerCase(Locale.ROOT);
        if (name.contains("tooth") || name.contains("dental")) return R.drawable.product_toothpaste;
        if (name.contains("soap") || name.contains("shampoo") || name.contains("handwash") || name.contains("body wash")) return R.drawable.product_soap;
        if (name.contains("milk") || name.contains("dairy")) return R.drawable.product_milk;
        if (name.contains("bread") || name.contains("bun") || name.contains("loaf")) return R.drawable.product_bread;
        if (name.contains("rice") || name.contains("grain")) return R.drawable.product_rice;
        if (name.contains("detergent") || name.contains("washing powder") || name.contains("laundry")
                || name.contains("dishwash") || name.contains("cleaner")) return R.drawable.product_detergent;
        return R.drawable.product_general;
    }

    private void removeItem(long id) {
        JSONArray items = Store.get(this);
        JSONArray kept = new JSONArray();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item != null && item.optLong("id") != id) kept.put(item);
        }
        Store.put(this, kept);
        drawItems();
    }

    private void showFirstLaunchSetup() {
        android.content.SharedPreferences prefs = getSharedPreferences("marketbell_setup", 0);
        if (prefs.getBoolean("asked", false)) return;
        prefs.edit().putBoolean("asked", true).apply();
        new AlertDialog.Builder(this)
            .setTitle("Set up home reminders")
            .setMessage("Allow background location and notifications for Home alerts. Nearby shop checks send device coordinates to the public Overpass service. If you search an address for Home, your device geocoder processes that search.")
            .setNegativeButton("Not now", (d, w) -> {})
            .setPositiveButton("Continue", (d, w) -> requestFirstPermissions())
            .show();
    }

    private void requestFirstPermissions() {
        java.util.ArrayList<String> asks = new java.util.ArrayList<>();
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) asks.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) asks.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) asks.add(Manifest.permission.POST_NOTIFICATIONS);
        if (asks.isEmpty()) askBackgroundLocation();
        else requestPermissions(asks.toArray(new String[0]), PERMISSION_REQUEST);
    }

    private void askBackgroundLocation() {
        if (Build.VERSION.SDK_INT < 29 || checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) return;
        new AlertDialog.Builder(this)
            .setTitle("Allow reminders in the background?")
            .setMessage("Choose Allow all the time so MarketBell can check Home and nearby shops while the app is closed. Android may ask you to change this in App info → Permissions → Location.")
            .setNegativeButton("Later", (d, w) -> {})
            .setPositiveButton("Open settings", (d, w) -> {
                if (Build.VERSION.SDK_INT >= 30) {
                    Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } else {
                    requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 11);
                }
            })
            .show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) askBackgroundLocation();
            else if (status != null) status.setText("Location permission is required for home alerts. You can allow it later in Android Settings.");
        }
    }

    private void startMonitoring() {
        if (Store.get(this).length() == 0) {
            status.setText("Add at least one product before turning reminders on.");
            return;
        }
        android.content.SharedPreferences home = getSharedPreferences("marketbell_home", MODE_PRIVATE);
        if (!home.getBoolean("has_home", false)) {
            status.setText("Set your current Home location first.");
            Toast.makeText(this, "Stand at home and tap Set this place as Home.", Toast.LENGTH_LONG).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestFirstPermissions();
            return;
        }
        if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askBackgroundLocation();
            status.setText("Allow background location, then tap again.");
            return;
        }
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager notifications = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (notifications != null && !notifications.canUseFullScreenIntent()) {
                new AlertDialog.Builder(this)
                    .setTitle("Allow full-screen reminders?")
                    .setMessage("Enable Allow full-screen notifications so the call-style shopping reminder can appear over your lock screen.")
                    .setNegativeButton("Later", (d, w) -> {})
                    .setPositiveButton("Open settings", (d, w) -> {
                        Intent settings = new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, android.net.Uri.parse("package:" + getPackageName()));
                        startActivity(settings);
                    })
                    .show();
                return;
            }
        }
        Intent intent = new Intent(this, LocationService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
        status.setText("Home reminders are on. Keep location and notifications available.");
    }
}
