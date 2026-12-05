package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;

final class Weather {
    static final long FRESH=30*60_000L;
    static final class Place {
        final String label; final double lat,lon;
        Place(String label,double lat,double lon) { this.label=label; this.lat=lat; this.lon=lon; }
    }
    static final class Reading {
        final double celsius; final int code; final boolean day; final long time;
        Reading(double value,int code,boolean day,long time) {
            this.celsius=value; this.code=code; this.day=day; this.time=time;
        }
        String label(boolean fahrenheit,long now) {
            int temp=(int)Math.round(fahrenheit?celsius*1.8+32:celsius);
            String old=now-time>=2*60*60_000L ? " · "+Math.max(2,(now-time)/3_600_000L)+"h ago" : "";
            return temp+(fahrenheit?"°F":"°C")+"  "+condition(code)+old;
        }
    }
    static String condition(int c) {
        if (c==0) return "Clear";
        if (c==1) return "Mostly clear";
        if (c==2) return "Partly cloudy";
        if (c==3) return "Overcast";
        if (c==45 || c==48) return "Fog";
        if (c>=51 && c<=55) return "Drizzle";
        if (c==56 || c==57) return "Freezing drizzle";
        if (c>=61 && c<=65) return "Rain";
        if (c==66 || c==67) return "Freezing rain";
        if (c>=71 && c<=77) return "Snow";
        if (c>=80 && c<=82) return "Rain showers";
        if (c==85 || c==86) return "Snow showers";
        if (c>=95 && c<=99) return "Thunderstorms";
        return "Conditions unavailable";
    }
    static List<Place> search(String query) throws Exception {
        String u="https://geocoding-api.open-meteo.com/v1/search?count=8&language="+
            Uri.encode(Locale.getDefault().getLanguage())+"&name="+Uri.encode(query);
        JSONArray rows=json(u).optJSONArray("results");
        List<Place> result=new ArrayList<>();
        if (rows!=null) for (int i=0;i<rows.length();i++) {
            JSONObject row=rows.getJSONObject(i);
            String label=row.getString("name"),region=row.optString("admin1"),country=row.optString("country_code");
            if (!region.isEmpty() && !region.equals(label)) label+=", "+region;
            if (!country.isEmpty()) label+=", "+country;
            result.add(new Place(label,row.getDouble("latitude"),row.getDouble("longitude")));
        }
        return result;
    }
    static Reading fetch(String coords) throws Exception {
        String[] parts=coords.split(",",-1);
        if (parts.length!=2) throw new IOException("Choose a weather location.");
        double lat=Double.parseDouble(parts[0]),lon=Double.parseDouble(parts[1]);
        if (!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)
            throw new IOException("Invalid coordinates.");
        JSONObject now=json("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+
            "&current=temperature_2m,weather_code,is_day&timeformat=unixtime").getJSONObject("current");
        return new Reading(now.getDouble("temperature_2m"),now.getInt("weather_code"),now.getInt("is_day")==1,
            now.getLong("time")*1000L);
    }
    private static JSONObject json(String url) throws Exception {
        HttpsURLConnection http=(HttpsURLConnection)new URL(url).openConnection();
        http.setConnectTimeout(7000); http.setReadTimeout(9000);
        try {
            if (http.getResponseCode()!=200) throw new IOException("Weather service returned "+http.getResponseCode()+".");
            try (InputStream in=http.getInputStream(); ByteArrayOutputStream bytes=new ByteArrayOutputStream()) {
                byte[] b=new byte[4096]; int n;
                while ((n=in.read(b))!=-1) {
                    if (bytes.size()+n>262144) throw new IOException("Weather response too large.");
                    bytes.write(b,0,n);
                }
                return new JSONObject(bytes.toString(StandardCharsets.UTF_8.name()));
            }
        } finally { http.disconnect(); }
    }
    static Reading cached(Context c,String coords) {
        SharedPreferences p=Store.of(c);
        if (coords.isEmpty() || !coords.equals(p.getString("weather.cache.place",""))) return null;
        return new Reading(p.getFloat("weather.temp",0),p.getInt("weather.code",0),
            p.getBoolean("weather.day",true),p.getLong("weather.time",0));
    }
    static void cache(Context c,String coords,Reading r) {
        Store.of(c).edit().putString("weather.cache.place",coords).putFloat("weather.temp",(float)r.celsius)
            .putInt("weather.code",r.code).putBoolean("weather.day",r.day).putLong("weather.time",r.time)
            .putLong("weather.fetch",System.currentTimeMillis()).apply();
    }
    private Weather() {}
}
