package com.example.marketbell;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;

public class AlertActivity extends Activity {
    private JSONArray queue = new JSONArray();
    private int index;
    private boolean animating;
    private FrameLayout itemCard;
    private TextView itemName;
    private TextView hint;
    private float downX, downY;
    private boolean testMode;
    private boolean stopRingingOnClose;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().setStatusBarColor(Color.rgb(12, 38, 31));
        getWindow().setNavigationBarColor(Color.rgb(12, 38, 31));
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true);
        testMode = getIntent().getBooleanExtra("test_mode", false);
        stopRingingOnClose = getIntent().getBooleanExtra("stop_ringing_on_close", false);

        try {
            String json = getIntent().getStringExtra("items_json");
            if (json != null) queue = new JSONArray(json);
        } catch (Exception ignored) {}
        if (queue.length() == 0) {
            String body = getIntent().getStringExtra("body");
            if (body != null && !body.trim().isEmpty()) {
                JSONObject fallback = new JSONObject();
                try { fallback.put("id", -1); fallback.put("name", body); queue.put(fallback); } catch (Exception ignored) {}
            }
        }
        render();
    }

    private void render() {
        if (index >= queue.length()) {
            dismissAlert();
            return;
        }
        JSONObject item = queue.optJSONObject(index);
        if (item == null) {
            index++;
            render();
            return;
        }

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setGravity(Gravity.CENTER_HORIZONTAL);
        screen.setPadding(dp(22), dp(42), dp(22), dp(28));
        screen.setBackgroundColor(Color.rgb(12, 38, 31));

        TextView brand = text("MARKETBELL", 13, Color.rgb(167, 220, 193), true);
        brand.setLetterSpacing(0.18f);
        brand.setGravity(Gravity.CENTER);
        screen.addView(brand, new LinearLayout.LayoutParams(-1, -2));

        TextView title = text(testMode ? "Call-style test" : "Shopping reminder", 28, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(10);
        screen.addView(title, titleParams);

        TextView progress = text(testMode ? "PREVIEW · your real list will not change" : ((index + 1) + " of " + queue.length() + " items"), 14, Color.rgb(191, 212, 200), false);
        progress.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, -2);
        progressParams.topMargin = dp(6);
        screen.addView(progress, progressParams);

        FrameLayout center = new FrameLayout(this);
        LinearLayout.LayoutParams centerParams = new LinearLayout.LayoutParams(-1, 0, 1);
        centerParams.topMargin = dp(26);
        centerParams.bottomMargin = dp(20);
        screen.addView(center, centerParams);

        itemCard = new FrameLayout(this);
        itemCard.setBackground(shape(Color.WHITE, 28, 0));
        itemCard.setElevation(dp(8));
        itemCard.setPadding(dp(22), dp(24), dp(22), dp(24));
        itemCard.setOnTouchListener((view, event) -> onCardTouch(event, item));
        FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(-1, dp(260), Gravity.CENTER);
        center.addView(itemCard, cardParams);

        LinearLayout cardContent = new LinearLayout(this);
        cardContent.setOrientation(LinearLayout.VERTICAL);
        cardContent.setGravity(Gravity.CENTER);
        itemCard.addView(cardContent, new FrameLayout.LayoutParams(-1, -1));

        TextView basket = text("🛒", 44, Color.rgb(22, 105, 82), true);
        basket.setGravity(Gravity.CENTER);
        cardContent.addView(basket, new LinearLayout.LayoutParams(-1, -2));

        itemName = text(item.optString("name", "Shopping item"), 30, Color.rgb(24, 43, 36), true);
        itemName.setGravity(Gravity.CENTER);
        itemName.setMaxLines(2);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.topMargin = dp(16);
        cardContent.addView(itemName, nameParams);

        hint = text("Swipe this card to choose an action", 14, Color.rgb(94, 111, 102), false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(12);
        cardContent.addView(hint, hintParams);

        TextView directions = text("RIGHT  ·  BOUGHT          UP  ·  5 MIN          LEFT  ·  SKIP", 11, Color.rgb(191, 212, 200), true);
        directions.setGravity(Gravity.CENTER);
        screen.addView(directions, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(-1, dp(62));
        buttonsParams.topMargin = dp(16);
        screen.addView(buttons, buttonsParams);
        addActionButton(buttons, "Bought", Color.rgb(39, 140, 94), 1);
        addActionButton(buttons, "5 min", Color.rgb(39, 105, 150), 2);
        addActionButton(buttons, "Skip", Color.rgb(107, 116, 110), 3);

        setContentView(screen);
        animating = false;
    }

    private void addActionButton(LinearLayout row, String title, int color, int action) {
        TextView button = text(title, 14, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(shape(color, 18, 0));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.leftMargin = dp(4);
        p.rightMargin = dp(4);
        row.addView(button, p);
        button.setOnClickListener(v -> performAction(action));
    }

    private boolean onCardTouch(MotionEvent event, JSONObject item) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = event.getRawY();
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - downX;
                float dy = event.getRawY() - downY;
                itemCard.setTranslationX(dx * 0.35f);
                itemCard.setTranslationY(dy < 0 ? dy * 0.35f : 0);
                if (Math.abs(dx) > dp(35) && Math.abs(dx) > Math.abs(dy)) {
                    hint.setText(dx > 0 ? "Release to mark as Bought →" : "← Release to skip this trip");
                } else if (dy < -dp(35)) {
                    hint.setText("Release to remind you in 5 minutes ↑");
                }
                return true;
            case MotionEvent.ACTION_UP:
                float moveX = event.getRawX() - downX;
                float moveY = event.getRawY() - downY;
                itemCard.setTranslationX(0);
                itemCard.setTranslationY(0);
                if (moveX > dp(90) && Math.abs(moveX) > Math.abs(moveY)) performAction(1);
                else if (moveX < -dp(90) && Math.abs(moveX) > Math.abs(moveY)) performAction(3);
                else if (moveY < -dp(90)) performAction(2);
                else hint.setText("Swipe this card to choose an action");
                return true;
            case MotionEvent.ACTION_CANCEL:
                itemCard.setTranslationX(0);
                itemCard.setTranslationY(0);
                return true;
        }
        return true;
    }

    private void performAction(int action) {
        if (animating || index >= queue.length()) return;
        JSONObject item = queue.optJSONObject(index);
        if (item == null) return;
        animating = true;
        float distance = dp(420);
        if (action == 1) {
            itemCard.animate().translationX(distance).alpha(0f).setDuration(230).withEndAction(() -> {
                if (testMode) Toast.makeText(this, "Preview only — your list was not changed.", Toast.LENGTH_SHORT).show();
                else markBought(item);
                index++;
                render();
            }).start();
        } else if (action == 2) {
            itemCard.animate().translationY(-distance).alpha(0f).setDuration(230).withEndAction(() -> {
                if (testMode) Toast.makeText(this, "Preview only — no snooze was scheduled.", Toast.LENGTH_SHORT).show();
                else scheduleFiveMinuteReminder(item);
                index++;
                render();
            }).start();
        } else {
            itemCard.animate().translationX(-distance).alpha(0f).setDuration(230).withEndAction(() -> {
                index++;
                render();
            }).start();
        }
    }

    private void markBought(JSONObject target) {
        long id = target.optLong("id", -1);
        if (id < 0) return;
        JSONArray current = Store.get(this);
        JSONArray kept = new JSONArray();
        for (int i = 0; i < current.length(); i++) {
            JSONObject item = current.optJSONObject(i);
            if (item != null && item.optLong("id") != id) kept.put(item);
        }
        Store.put(this, kept);
    }

    private void scheduleFiveMinuteReminder(JSONObject item) {
        Intent intent = new Intent(this, LocationService.class);
        intent.setAction(LocationService.REMIND_ITEM);
        intent.putExtra("reminder_item", item.toString());
        int requestCode = (int) (item.optLong("id", System.currentTimeMillis()) & 0x7fffffff);
        PendingIntent pending = PendingIntent.getForegroundService(this, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        long trigger = System.currentTimeMillis() + 5 * 60_000L;
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending);
        } catch (SecurityException e) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending);
        }
        Toast.makeText(this, "I’ll remind you in 5 minutes.", Toast.LENGTH_SHORT).show();
    }

    private void dismissAlert() {
        if (stopRingingOnClose) {
            Intent stop = new Intent(this, LocationService.class).setAction(LocationService.STOP);
            try { startService(stop); } catch (Exception ignored) {}
        }
        finish();
    }
}
