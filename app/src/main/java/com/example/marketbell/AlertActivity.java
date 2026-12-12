package com.example.marketbell;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;

public class AlertActivity extends Activity {
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);getWindow().setStatusBarColor(Color.rgb(18,63,54));
        LinearLayout box=new LinearLayout(this);box.setGravity(Gravity.CENTER);box.setOrientation(1);box.setPadding(dp(28),dp(30),dp(28),dp(30));box.setBackgroundColor(Color.rgb(248,249,246));
        TextView icon=new TextView(this);icon.setText("🛒");icon.setTextSize(60);icon.setGravity(Gravity.CENTER);box.addView(icon);
        TextView title=new TextView(this);title.setText("Shopping reminder");title.setTextSize(28);title.setTextColor(Color.rgb(18,63,54));title.setGravity(Gravity.CENTER);box.addView(title);
        TextView message=new TextView(this);message.setText(getIntent().getStringExtra("body")!=null?getIntent().getStringExtra("body"):"You left your saved place. Pick up your shopping list!");message.setTextSize(22);message.setGravity(Gravity.CENTER);message.setPadding(0,dp(18),0,dp(26));box.addView(message);
        Button stop=new Button(this);stop.setText("Stop ringing");box.addView(stop,new LinearLayout.LayoutParams(-1,dp(58)));stop.setOnClickListener(v->{Intent i=new Intent(this,LocationService.class).setAction(LocationService.STOP);startService(i);finish();});
        TextView hint=new TextView(this);hint.setText("Your products stay in the app until you remove them.");hint.setTextSize(14);hint.setGravity(Gravity.CENTER);hint.setPadding(0,dp(14),0,0);box.addView(hint);setContentView(box);
    }
}
