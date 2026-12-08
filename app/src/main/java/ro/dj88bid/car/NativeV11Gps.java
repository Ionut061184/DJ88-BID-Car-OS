package ro.dj88bid.car;
import android.app.Activity;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
/** Same fix rejection rules as BidGpsSpeed; no WebView or stored route. */
final class NativeV11Gps implements LocationListener {
 interface Sink{void accept(Location fix);}
 private final Activity host;private final Sink sink;private final LocationManager manager;
 private final Handler h=new Handler(Looper.getMainLooper());private boolean running;private long lastFix=-1;
 NativeV11Gps(Activity a,Sink s){host=a;sink=s;manager=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);}
 private void clear(){if(lastFix<0)return;lastFix=-1;sink.accept(null);}
 private final Runnable expiry=new Runnable(){public void run(){if(!running)return;if(lastFix>=0&&SystemClock.elapsedRealtime()-lastFix>4000)clear();h.postDelayed(this,1000);}};
 void start(){if(running||manager==null||host.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;clear();try{manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,500L,0f,this,Looper.getMainLooper());running=true;h.post(expiry);}catch(Exception ex){clear();}}
 void stop(){running=false;h.removeCallbacks(expiry);try{if(manager!=null)manager.removeUpdates(this);}catch(Exception ignored){}clear();}
 @Override public void onLocationChanged(Location l){if(!running)return;long age=SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos();float speed=l.getSpeed();
 if(!LocationManager.GPS_PROVIDER.equals(l.getProvider())||age<0||age>4000000000L||!l.hasSpeed()||l.isFromMockProvider()||!l.hasAccuracy()||l.getAccuracy()>50f||(Build.VERSION.SDK_INT>=26&&l.hasSpeedAccuracy()&&l.getSpeedAccuracyMetersPerSecond()>3f)||Float.isNaN(speed)||Float.isInfinite(speed)||speed<0||speed>100){clear();return;}
 lastFix=l.getElapsedRealtimeNanos()/1000000L;sink.accept(new Location(l));}
 @Override public void onProviderDisabled(String provider){clear();}
 @Override public void onProviderEnabled(String provider){}
 @Override public void onStatusChanged(String provider,int status,Bundle extras){}
}
