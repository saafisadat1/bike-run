package com.bikerun.app;
import android.content.Context;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class RideStore {
    public static class Ride {
        public long start, end; public double distM, maxKmh, avgKmh;
        public String date() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(start)); }
    }
    private static File file(Context c){ return new File(c.getFilesDir(), "rides.txt"); }
    public static synchronized void save(Context c, Ride r){
        try {
            FileWriter w = new FileWriter(file(c), true);
            w.write(r.start+"|"+r.end+"|"+r.distM+"|"+r.maxKmh+"|"+r.avgKmh+"\n"); w.close();
        } catch(Exception ignored){}
    }
    public static synchronized List<Ride> all(Context c){
        List<Ride> out = new ArrayList<>();
        try {
            BufferedReader br = new BufferedReader(new FileReader(file(c)));
            String line;
            while((line=br.readLine())!=null){
                String[] p=line.split("\\|"); if(p.length<5) continue;
                Ride r=new Ride(); r.start=Long.parseLong(p[0]); r.end=Long.parseLong(p[1]);
                r.distM=Double.parseDouble(p[2]); r.maxKmh=Double.parseDouble(p[3]); r.avgKmh=Double.parseDouble(p[4]);
                out.add(r);
            } br.close();
        } catch(Exception ignored){}
        Collections.reverse(out); return out;
    }
    public static double todayTotalM(Context c){
        String today=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());
        double t=0; for(Ride r: all(c)) if(r.date().equals(today)) t+=r.distM; return t;
    }
    public static String bn(double v){ return String.format(Locale.US,"%.2f",v)
        .replace('0','০').replace('1','১').replace('2','২').replace('3','৩').replace('4','৪')
        .replace('5','৫').replace('6','৬').replace('7','৭').replace('8','৮').replace('9','৯'); }
    public static String bnInt(long v){ return bn(v).replace(".00",""); }
}
