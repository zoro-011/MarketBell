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

public class MainActivity extends Activity {
    private static final int PERMISSION_REQUEST = 10;
    private EditText product;
    private TextView status;
    private LinearLayout list;
    private TextView count;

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
        TextView mark = label("🛒", 25, Color.rgb(22, 105, 82), true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(shape(Color.rgb(225, 241, 232), 16, 0));
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView brand = label("MarketBell", 24, Color.rgb(20, 63, 52), true);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(0, -2, 1);
        brandParams.leftMargin = dp(12);
        brandRow.addView(brand, brandParams);
        TextView live = label("SHOP ALERTS", 10, Color.rgb(22, 105, 82), true);
        live.setPadding(dp(10), dp(8), dp(10), dp(8));
        live.setBackground(shape(Color.rgb(225, 241, 232), 20, 0));
        brandRow.addView(live);
        page.addView(brandRow, params(-1, -2, 28));

        page.addView(label("Shopping list, ready when you are.", 32, Color.rgb(24, 43, 36), true), params(-1, -2, 8));
        TextView subtitle = label("Add the things you forget. MarketBell will ring when you get close to a mapped shop.", 15, Color.rgb(94, 111, 102), false);
        subtitle.setLineSpacing(dp(3), 1f);
        page.addView(subtitle, params(-1, -2, 22));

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
        status = label("Ready to check nearby shops when reminders are on.", 13, Color.rgb(49, 81, 66), false);
        status.setLineSpacing(dp(2), 1f);
        statusCard.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(statusCard, params(-1, -2, 24));

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView listTitle = label("Your shopping list", 20, Color.rgb(24, 43, 36), true);
        heading.addView(listTitle, new LinearLayout.LayoutParams(0, -2, 1));
        count = label("0 items", 12, Color.rgb(94, 111, 102), false);
        heading.addView(count);
        page.addView(heading, params(-1, -2, 12));

        list = column();
        page.addView(list, params(-1, -2, 20));

        LinearLayout note = column();
        note.setPadding(dp(16), dp(14), dp(16), dp(14));
        note.setBackground(shape(Color.WHITE, 16, Color.rgb(229, 235, 230)));
        note.addView(label("A quick note", 14, Color.rgb(24, 43, 36), true), params(-1, -2, 5));
        TextView noteText = label("Shop matching uses OpenStreetMap data and needs internet. Location reminders work only while location access is allowed. This prototype may miss shops that aren’t mapped.", 12, Color.rgb(94, 111, 102), false);
        noteText.setLineSpacing(dp(2), 1f);
        note.addView(noteText);
        page.addView(note, params(-1, -2, 16));

        Button monitor = actionButton("Turn on shop reminders", true);
        page.addView(monitor, new LinearLayout.LayoutParams(-1, dp(54)));
        monitor.setOnClickListener(v -> startMonitoring());

        setContentView(scroll);
        drawItems();
        showFirstLaunchSetup();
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
            status.setText("Added. It will be included in your next nearby-shop alert.");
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
            TextView icon = label("○", 19, Color.rgb(63, 133, 102), true);
            icon.setGravity(Gravity.CENTER);
            row.addView(icon, new LinearLayout.LayoutParams(dp(35), dp(38)));
            TextView text = label(name, 17, Color.rgb(36, 54, 45), true);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0, -2, 1);
            nameParams.leftMargin = dp(8);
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
            .setTitle("Set up shop reminders")
            .setMessage("MarketBell needs location access to find nearby mapped shops and notifications to alert you. A shop search sends your device coordinates to the public Overpass API when reminders are on.")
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
            .setMessage("Choose Allow all the time so MarketBell can check for nearby shops while the app is closed. Android may ask you to change this in App info → Permissions → Location.")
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
            else if (status != null) status.setText("Location permission is required for shop alerts. You can allow it later in Android Settings.");
        }
    }

    private void startMonitoring() {
        if (Store.get(this).length() == 0) {
            status.setText("Add at least one product before turning reminders on.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestFirstPermissions();
            return;
        }
        if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askBackgroundLocation();
            status.setText("Allow background location, then tap this button again.");
            return;
        }
        Intent intent = new Intent(this, LocationService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
        status.setText("Shop reminders are on. Keep location and internet available.");
    }
}
