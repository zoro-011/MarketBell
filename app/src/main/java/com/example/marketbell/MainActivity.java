package com.example.marketbell;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.json.*;

public class MainActivity extends Activity {
    EditText product; TextView status; LinearLayout list; double lat,lon; boolean gotLocation;
    int pad(int n){return (int)(n*getResources().getDisplayMetrics().density);}
    TextView text(String s,int size){ TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(29,45,41));t.setPadding(0,pad(8),0,pad(8));return t; }
    @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(Color.rgb(18,63,54));
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(pad(22),pad(20),pad(22),pad(12));root.setBackgroundColor(Color.rgb(248,249,246));
        TextView title=text("MarketBell",30);title.setTextColor(Color.rgb(18,63,54));root.addView(title);
        root.addView(text("Remember the little things when you reach the market.",15));
        product=new EditText(this);product.setSingleLine(true);product.setHint("What do you need?  e.g. Soap");root.addView(product,new LinearLayout.LayoutParams(-1,pad(54)));
        Button add=new Button(this);add.setText("＋  Add item at this place");root.addView(add); add.setOnClickListener(v->captureLocation());
        status=text("Add products while at home. The app will ring when you leave that saved place.",13);root.addView(status);
        TextView sub=text("YOUR REMINDERS",12);sub.setTextColor(Color.rgb(94,112,105));root.addView(sub);
        ScrollView scroll=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(1);scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        Button monitor=new Button(this);monitor.setText("Turn location reminders on");root.addView(monitor);monitor.setOnClickListener(v->startMonitoring());
        setContentView(root); drawItems(); showFirstLaunchSetup();
    }
    void showFirstLaunchSetup(){
        android.content.SharedPreferences p=getSharedPreferences("marketbell_setup",0);
        if(p.getBoolean("asked",false))return;
        p.edit().putBoolean("asked",true).apply();
        new AlertDialog.Builder(this).setTitle("Set up reminders").setMessage("MarketBell needs location permission to know when you leave home and notification permission to alert you. You can change these choices later in Android Settings.").setNegativeButton("Not now",(d,w)->{}).setPositiveButton("Continue",(d,w)->requestFirstPermissions()).show();
    }
    void requestFirstPermissions(){
        java.util.ArrayList<String> asks=new java.util.ArrayList<>();
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)asks.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)asks.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)asks.add(Manifest.permission.POST_NOTIFICATIONS);
        if(!asks.isEmpty())requestPermissions(asks.toArray(new String[0]),10);
        else askBackgroundLocation();
    }
    void askBackgroundLocation(){
        if(Build.VERSION.SDK_INT<29||checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)==PackageManager.PERMISSION_GRANTED)return;
        new AlertDialog.Builder(this).setTitle("Allow reminders when the app is closed?").setMessage("Choose Allow all the time for location reminders to work in the background. On Android 11 and newer, Android opens App info; tap Permissions, Location, then Allow all the time.").setNegativeButton("Later",(d,w)->{}).setPositiveButton("Open settings",(d,w)->{
            if(Build.VERSION.SDK_INT>=30){Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()));startActivity(i);}
            else requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},3);
        }).show();
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==10){
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)askBackgroundLocation();
            else status.setText("Location access is needed for location reminders. You can enable it in Android Settings.");
        }
    }
    void captureLocation(){
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);status.setText("Allow location, then tap Add again.");return;}
        try {LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=null;for(String p:lm.getProviders(true)){Location x=lm.getLastKnownLocation(p);if(x!=null&&(best==null||x.getTime()>best.getTime()))best=x;}
            if(best==null){status.setText("No recent location yet. Turn on GPS and try again.");return;} lat=best.getLatitude();lon=best.getLongitude();gotLocation=true;
            String name=product.getText().toString().trim();if(name.isEmpty()){status.setText("Type a product first.");return;}
            JSONArray a=Store.get(this);JSONObject item=new JSONObject();item.put("id",System.currentTimeMillis());item.put("name",name);item.put("lat",lat);item.put("lon",lon);item.put("fired",false);a.put(item);Store.put(this,a);product.setText("");status.setText("Saved. You will be reminded when you leave this place.");drawItems();
        }catch(Exception e){status.setText("Couldn't save this reminder. Check location permission.");}
    }
    void drawItems(){list.removeAllViews();JSONArray a=Store.get(this);if(a.length()==0){list.addView(text("No products yet",15));return;}for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;String name=o.optString("name");long id=o.optLong("id");LinearLayout row=new LinearLayout(this);row.setOrientation(0);TextView label=text("🛒  "+name+(o.optBoolean("fired")?"  · alerted":""),18);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));Button del=new Button(this);del.setText("Remove");row.addView(del);del.setOnClickListener(v->{JSONArray now=Store.get(this),out=new JSONArray();for(int j=0;j<now.length();j++){JSONObject x=now.optJSONObject(j);if(x!=null&&x.optLong("id")!=id)out.put(x);}Store.put(this,out);drawItems();});list.addView(row);View line=new View(this);line.setBackgroundColor(Color.rgb(225,230,225));list.addView(line,new LinearLayout.LayoutParams(-1,pad(1)));}}
    void startMonitoring(){if(Store.get(this).length()==0){status.setText("Add a product first.");return;}if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);return;}
        if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)!=PackageManager.PERMISSION_GRANTED){askBackgroundLocation();status.setText("Allow background location in Android Settings, then tap again.");return;}
        Intent i=new Intent(this,LocationService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Location reminders are on. Keep MarketBell allowed in your phone's battery settings.");}
}



