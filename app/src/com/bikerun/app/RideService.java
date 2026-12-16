package com.bikerun.app;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import android.util.Log;
import java.util.Locale;

public class RideService extends Service implements LocationListener {
    public static volatile boolean running=false;
    public static volatile double distM=0, speedKmh=0, maxKmh=0;
    public static volatile long startTime=0;
    public static volatile boolean returnedHome=false;
    public static volatile double todayBeforeM=0;
    private LocationManager lm; private Location last=null, startLoc=null;
    private PowerManager.WakeLock wake;
    private long slowSince=0;
    public static final String ACTION_STOP="com.bikerun.STOP";

    public IBinder onBind(Intent i){ return null; }
    public int onStartCommand(Intent intent, int flags, int startId){
        if(intent!=null && ACTION_STOP.equals(intent.getAction())){ finishRide(); return START_NOT_STICKY; }
        if(running) return START_STICKY;
        running=true; distM=0; speedKmh=0; maxKmh=0; returnedHome=false; last=null; startLoc=null;
        startTime=System.currentTimeMillis();
        todayBeforeM=RideStore.todayTotalM(this);
        createChannel();
        Notification n=buildNotif("যাত্রা চলছে… GPS খোঁজা হচ্ছে");
        if(Build.VERSION.SDK_INT>=29) startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        else startForeground(1,n);
        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
        wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"bikerun:ride"); wake.acquire(12*60*60*1000L);
        lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        try{
            if(lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000,3,this);
            if(lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,5000,10,this);
        }catch(SecurityException e){ Log.e("bikerun","perm",e); }
        return START_STICKY;
    }
    void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("ride","যাত্রা",NotificationManager.IMPORTANCE_LOW));
            nm.createNotificationChannel(new NotificationChannel("alert","সতর্কতা",NotificationManager.IMPORTANCE_DEFAULT));
        }
    }
    Notification buildNotif(String text){
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE);
        Intent stop=new Intent(this,RideService.class).setAction(ACTION_STOP);
        PendingIntent ps=PendingIntent.getService(this,1,stop,PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT>=26 ?
            new Notification.Builder(this,"ride") : new Notification.Builder(this);
        return b.setContentTitle("🏍️ বাইক রান").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).setOngoing(true)
            .setContentIntent(pi).addAction(android.R.drawable.ic_media_pause,"⏹ শেষ",ps).build();
    }
    void updateNotif(){
        double today=(todayBeforeM+distM)/1000.0;
        String t=String.format(Locale.US,"এই যাত্রা %.2f কিমি • আজ মোট %.2f কিমি • %.0f কিমি/ঘণ্টা",distM/1000,today,speedKmh);
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.notify(1,buildNotif(t));
    }
    public void onLocationChanged(Location loc){
        if(!running) return;
        if(loc.hasAccuracy() && loc.getAccuracy()>50) return;
        if(startLoc==null){ startLoc=loc; last=loc; updateNotif(); return; }
        double d=last.distanceTo(loc);
        long dt=Math.max(1,(loc.getTime()-last.getTime())/1000);
        double impliedKmh=(d/dt)*3.6;
        if(d<5){ speedKmh=loc.hasSpeed()?loc.getSpeed()*3.6:0; checkReturn(loc); return; }
        if(impliedKmh>180) return; // GPS jump
        distM+=d; last=loc;
        speedKmh=loc.hasSpeed()?loc.getSpeed()*3.6:impliedKmh;
        if(speedKmh>maxKmh && speedKmh<200) maxKmh=speedKmh;
        updateNotif(); checkReturn(loc);
    }
    void checkReturn(Location loc){
        if(returnedHome||startLoc==null||distM<500) return;
        double fromStart=startLoc.distanceTo(loc);
        if(fromStart<=100 && speedKmh<8){
            if(slowSince==0) slowSince=System.currentTimeMillis();
            if(System.currentTimeMillis()-slowSince>20000){
                returnedHome=true;
                double today=(todayBeforeM+distM)/1000.0;
                Intent open=new Intent(this,MainActivity.class);
                PendingIntent pi=PendingIntent.getActivity(this,2,open,PendingIntent.FLAG_IMMUTABLE);
                Notification.Builder b=Build.VERSION.SDK_INT>=26?
                    new Notification.Builder(this,"alert"):new Notification.Builder(this);
                Notification n=b.setContentTitle("🏠 শুরুর জায়গায় ফিরে এসেছেন")
                    .setContentText(String.format(Locale.US,"আজ মোট %.2f কিমি চালিয়েছেন। যাত্রা শেষ করতে app খুলুন।",today))
                    .setSmallIcon(android.R.drawable.ic_menu_mylocation).setAutoCancel(true)
                    .setContentIntent(pi).build();
                ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(2,n);
            }
        } else slowSince=0;
    }
    public synchronized void finishRide(){
        if(!running){ stopSelf(); return; }
        running=false;
        if(lm!=null) lm.removeUpdates(this);
        long end=System.currentTimeMillis();
        if(distM>=50){
            RideStore.Ride r=new RideStore.Ride();
            r.start=startTime; r.end=end; r.distM=distM; r.maxKmh=maxKmh;
            double hrs=(end-startTime)/3600000.0; r.avgKmh=hrs>0?(distM/1000)/hrs:0;
            RideStore.save(this,r);
        }
        if(wake!=null&&wake.isHeld()) wake.release();
        stopForeground(true); stopSelf();
    }
    public void onDestroy(){ if(running) finishRide(); super.onDestroy(); }
    public void onStatusChanged(String p,int s,Bundle b){}
    public void onProviderEnabled(String p){}
    public void onProviderDisabled(String p){}
}
