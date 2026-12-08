package ro.dj88bid.car;
import java.util.Locale;
/** Unknown system signals remain unknown. No CPU temperature inferred from battery. */
public final class V11SystemSnapshot {
    public enum State { ON, OFF, UNKNOWN }
    public final State wifi,bluetooth;
    public final int batteryPercent,brightnessPercent,volumePercent;
    public V11SystemSnapshot(State wifi,State bluetooth,int battery,int scale,int brightness,int volume,int maxVolume){
        this.wifi=wifi==null?State.UNKNOWN:wifi;this.bluetooth=bluetooth==null?State.UNKNOWN:bluetooth;
        batteryPercent=percent(battery,scale);brightnessPercent=percent(brightness,255);volumePercent=percent(volume,maxVolume);
    }
    public static int percent(int v,int max){return v<0||max<=0||v>max?-1:(int)Math.round(v*100.0/max);}
    public static String displayPercent(int v){return v<0||v>100?"—":v+"%";}
    public String label(String id){
        if(id==null)return "—";
        switch(id){case "a_wi_fi":return label(wifi);case "a_bluetooth":return label(bluetooth);case "a_battery":return displayPercent(batteryPercent);case "a_light":return displayPercent(brightnessPercent);case "p_vol_min":case "p_vol_max":return displayPercent(volumePercent);default:return "—";}
    }
    public static String label(State s){return s==State.ON?"ON":s==State.OFF?"OFF":"—";}
    public static String duration(long ms){if(ms<0)return "—";long sec=ms/1000;return String.format(Locale.ROOT,"%02d:%02d:%02d",sec/3600,(sec/60)%60,sec%60);}
    public static String mediaTime(long ms){if(ms<0)return "—";long sec=ms/1000;return String.format(Locale.ROOT,"%d:%02d",sec/60,sec%60);}
    public static String tripValue(V11TripMetrics t,String id){
        if(t==null||!t.observed()||id==null)return "—";
        switch(id){case "c_odometr":return decimal(t.distanceKm(),"km");case "c_average_speed":return decimal(t.averageKmh(),"km/h");case "c_speed_max":return decimal(t.maximumKmh(),"km/h");case "c_time_all":return duration(t.totalMs());case "c_time_stop":return duration(t.stoppedMs());case "c_time_work":return duration(t.movingMs());default:return "—";}
    }
    private static String decimal(double v,String unit){return Double.isFinite(v)?String.format(Locale.ROOT,"%.1f %s",v,unit):"—";}
}
