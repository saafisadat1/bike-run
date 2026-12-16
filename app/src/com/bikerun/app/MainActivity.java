package com.bikerun.app;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    TextView todayKm, rideKm, speedTv, durTv, banner, listTv;
    Button startBtn;
    Handler h=new Handler(Looper.getMainLooper());
    Runnable tick=new Runnable(){ public void run(){ refresh(); h.postDelayed(this,1000);} };

    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    TextView tv(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold) t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER); return t;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView sv=new ScrollView(this); sv.setBackgroundColor(0xFF0D1226);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(28),dp(20),dp(28)); sv.addView(root);

        root.addView(tv("🏍️ বাইক রান",30,0xFFFFFFFF,true));
        ImageView bikeImg=new ImageView(this);
        bikeImg.setImageResource(getResources().getIdentifier("hero_ignitor","drawable",getPackageName()));
        bikeImg.setAdjustViewBounds(true); bikeImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(-1,dp(170)); il.topMargin=dp(8);
        root.addView(bikeImg,il);
        root.addView(tv("Hero Ignitor 125",17,0xFFFFC94D,true));
        root.addView(tv("আজকে কত কিলোমিটার চালালেন, নিজে নিজেই হিসাব হবে",14,0xFFB8C0E0,false));
        banner=tv("",15,0xFF0D1226,true); banner.setBackgroundColor(0xFFFFC94D);
        banner.setPadding(dp(12),dp(12),dp(12),dp(12)); banner.setVisibility(View.GONE);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2); bl.topMargin=dp(16);
        root.addView(banner,bl);

        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(0xFF1A2145); card.setPadding(dp(16),dp(20),dp(16),dp(20));
        LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,-2); cl.topMargin=dp(20);
        card.addView(tv("আজকের মোট",15,0xFFB8C0E0,false));
        todayKm=tv("০.০০ কিমি",44,0xFFFFC94D,true); card.addView(todayKm);
        root.addView(card,cl);

        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,-2); rl.topMargin=dp(14);
        rideKm=stat(row,"এই যাত্রা","০.০০ কিমি");
        speedTv=stat(row,"গতি","০ কিমি/ঘণ্টা");
        durTv=stat(row,"সময়","০০:০০");
        root.addView(row,rl);

        startBtn=new Button(this); startBtn.setTextSize(20); startBtn.setTypeface(Typeface.DEFAULT_BOLD);
        startBtn.setTextColor(0xFFFFFFFF); startBtn.setPadding(dp(16),dp(18),dp(16),dp(18));
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2); sl.topMargin=dp(20);
        startBtn.setOnClickListener(v->{
            if(RideService.running){
                startService(new Intent(this,RideService.class).setAction(RideService.ACTION_STOP));
                Toast.makeText(this,"যাত্রা শেষ, হিসাব save হয়েছে",Toast.LENGTH_LONG).show();
            } else startRide();
        });
        root.addView(startBtn,sl);

        Button batt=new Button(this); batt.setText("🔋 Battery সেটিং (ঠিকমতো হিসাবের জন্য)");
        batt.setTextColor(0xFFB8C0E0); batt.setBackgroundColor(0xFF1A2145);
        LinearLayout.LayoutParams bbl=new LinearLayout.LayoutParams(-1,-2); bbl.topMargin=dp(12);
        batt.setOnClickListener(v->{
            try{ Intent i=new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:"+getPackageName())); startActivity(i);
            }catch(Exception e){ Toast.makeText(this,"Settings → Battery → বাইক রান → Unrestricted করুন",Toast.LENGTH_LONG).show(); }
        });
        root.addView(batt,bbl);

        TextView note=tv("নোট: যাত্রা শুরুর আগে Location (GPS) চালু রাখুন। Internet লাগবে না। Screen বন্ধ থাকলেও হিসাব চলবে।",13,0xFF8A93B8,false);
        note.setPadding(0,dp(14),0,0); root.addView(note);

        TextView hist=tv("📋 যাত্রার ইতিহাস",20,0xFFFFFFFF,true); hist.setGravity(Gravity.LEFT);
        hist.setPadding(0,dp(22),0,dp(8)); root.addView(hist);
        listTv=tv("",15,0xFFDCE2FF,false); listTv.setGravity(Gravity.LEFT); root.addView(listTv);

        setContentView(sv);
        askPerms();
    }
    TextView stat(LinearLayout row,String label,String val){
        LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(0xFF1A2145); c.setPadding(dp(6),dp(12),dp(6),dp(12));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1); p.setMargins(dp(4),0,dp(4),0);
        c.addView(tv(label,12,0xFFB8C0E0,false));
        TextView v=tv(val,16,0xFFFFFFFF,true); c.addView(v); row.addView(c,p); return v;
    }
    void askPerms(){
        List<String> need=new ArrayList<>();
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
            need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            need.add(Manifest.permission.POST_NOTIFICATIONS);
        if(!need.isEmpty()) requestPermissions(need.toArray(new String[0]),1);
    }
    void startRide(){
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            Toast.makeText(this,"Location অনুমতি ছাড়া কিলোমিটার মাপা যাবে না। অনুমতি দিন।",Toast.LENGTH_LONG).show();
            askPerms(); return;
        }
        Intent i=new Intent(this,RideService.class);
        if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
        Toast.makeText(this,"যাত্রা শুরু! এখন বাইক চালান।",Toast.LENGTH_SHORT).show();
    }
    void refresh(){
        double today=RideStore.todayTotalM(this)+(RideService.running?RideService.distM:0);
        todayKm.setText(RideStore.bn(today/1000)+" কিমি");
        rideKm.setText(RideStore.bn(RideService.distM/1000)+" কিমি");
        speedTv.setText(RideStore.bnInt(Math.round(RideService.speedKmh))+" কিমি/ঘণ্টা");
        if(RideService.running){
            long s=(System.currentTimeMillis()-RideService.startTime)/1000;
            durTv.setText(RideStore.bnInt(s/3600)+":"+String.format(Locale.US,"%02d", (s%3600)/60)+":"+String.format(Locale.US,"%02d",s%60));
            startBtn.setText("⏹ যাত্রা শেষ করুন"); startBtn.setBackgroundColor(0xFFE53935);
        } else {
            durTv.setText("০:০০:০০");
            startBtn.setText("▶ যাত্রা শুরু করুন"); startBtn.setBackgroundColor(0xFF1E9E5A);
        }
        if(RideService.returnedHome && RideService.running){
            banner.setVisibility(View.VISIBLE);
            banner.setText("🏠 আপনি শুরুর জায়গায় ফিরে এসেছেন!\nআজ মোট "+RideStore.bn(today/1000)+" কিমি চালিয়েছেন।");
        } else banner.setVisibility(View.GONE);
        // history grouped
        StringBuilder sb=new StringBuilder(); String curDate=""; double dayTotal=0;
        List<RideStore.Ride> rides=RideStore.all(this);
        SimpleDateFormat tf=new SimpleDateFormat("hh:mm a",Locale.US);
        for(RideStore.Ride r: rides){
            if(!r.date().equals(curDate)){
                if(!curDate.isEmpty()) sb.append("   ── দিনের মোট: ").append(RideStore.bn(dayTotal/1000)).append(" কিমি\n\n");
                curDate=r.date(); dayTotal=0; sb.append("📅 ").append(curDate).append("\n");
            }
            dayTotal+=r.distM;
            long mins=(r.end-r.start)/60000;
            sb.append("   ").append(tf.format(new Date(r.start))).append("  •  ")
              .append(RideStore.bn(r.distM/1000)).append(" কিমি  •  ")
              .append(RideStore.bnInt(mins)).append(" মিনিট  •  সর্বোচ্চ ")
              .append(RideStore.bnInt(Math.round(r.maxKmh))).append(" কিমি/ঘণ্টা\n");
        }
        if(!curDate.isEmpty()) sb.append("   ── দিনের মোট: ").append(RideStore.bn(dayTotal/1000)).append(" কিমি\n");
        if(rides.isEmpty()) sb.append("এখনো কোনো যাত্রা নেই। ▶ যাত্রা শুরু চাপ দিয়ে বাইক চালান।");
        listTv.setText(sb.toString());
    }
    protected void onResume(){ super.onResume(); h.post(tick); }
    protected void onPause(){ super.onPause(); h.removeCallbacks(tick); }
}
