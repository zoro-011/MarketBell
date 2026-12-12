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

public class LocationService extends Service {
    static final String CHANNEL="marketbell_alerts", STOP="STOP_RING";
    LocationManager manager; MediaPlayer player;
    final LocationListener listener = new LocationListener(){@Override public void onLocationChanged(Location loc){check(loc);}};
    @Override public void onCreate(){super.onCreate();manager=(LocationManager)getSystemService(LOCATION_SERVICE);createChannel();}
    void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"MarketBell alerts",NotificationManager.IMPORTANCE_HIGH);c.setDescription("Location reminders and ringing alerts");c.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);c.enableVibration(true);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&STOP.equals(intent.getAction())){stopSound();JSONArray a=Store.get(this);for(int n=0;n<a.length();n++){JSONObject o=a.optJSONObject(n);if(o!=null&&o.optBoolean("fired"))try{o.put("fired",false);}catch(Exception ignored){}}Store.put(this,a);notifyStatus("Ringing stopped","Your shopping reminder is still saved.",false);return START_STICKY;}
        startForeground(10,build("Watching your saved places","You'll be alerted when you leave one.",false));
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED){
            try{manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,30000,0,listener,Looper.getMainLooper());}catch(Exception ignored){}
            try{manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,30000,0,listener,Looper.getMainLooper());}catch(Exception ignored){}
        }
        try{Location last=manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);if(last!=null)check(last);}catch(Exception ignored){}
        return START_STICKY;
    }
    void check(Location loc){JSONArray a=Store.get(this);boolean changed=false;StringBuilder due=new StringBuilder();
        for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null||o.optBoolean("fired"))continue;float[] d=new float[1];Location.distanceBetween(loc.getLatitude(),loc.getLongitude(),o.optDouble("lat"),o.optDouble("lon"),d);boolean inside=d[0]<=150;
            if(inside&&!o.optBoolean("armed")){try{o.put("armed",true);changed=true;}catch(Exception ignored){}}
            else if(!inside&&o.optBoolean("armed")){try{o.put("fired",true);o.put("armed",false);changed=true;}catch(Exception ignored){}if(due.length()>0)due.append(", ");due.append(o.optString("name"));}
        }
        if(changed)Store.put(this,a);
        if(due.length()>0){startSound();notifyStatus("Time to shop",due.toString(),true);}
    }
    void startSound(){try{if(player!=null&&player.isPlaying())return; Uri uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);if(uri==null)uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);player=new MediaPlayer();player.setDataSource(this,uri);player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());player.setLooping(true);player.prepare();player.start();}catch(Exception ignored){}}
    void stopSound(){try{if(player!=null){player.stop();player.release();player=null;}}catch(Exception ignored){}}
    Notification build(String title,String body,boolean alarm){Intent full=new Intent(this,AlertActivity.class).putExtra("body",body);PendingIntent pi=PendingIntent.getActivity(this,1,full,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);Intent stop=new Intent(this,LocationService.class).setAction(STOP);PendingIntent si=PendingIntent.getService(this,2,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setPriority(Notification.PRIORITY_MAX).setCategory(alarm?Notification.CATEGORY_ALARM:Notification.CATEGORY_SERVICE).setOngoing(!alarm).setContentIntent(pi).setAutoCancel(false).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Stop ringing",si).build());
        if(alarm)b.setFullScreenIntent(pi,true).setSound(null).setVibrate(new long[]{0,500,250,500});return b.build();}
    void notifyStatus(String title,String body,boolean alarm){((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(10,build(title,body,alarm));}
    @Override public void onDestroy(){stopSound();try{manager.removeUpdates(listener);}catch(Exception ignored){}super.onDestroy();}
    @Override public android.os.IBinder onBind(Intent i){return null;}
}



