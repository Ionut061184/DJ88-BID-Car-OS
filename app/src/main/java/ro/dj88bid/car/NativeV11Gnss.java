package ro.dj88bid.car;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.location.GnssStatus;
import android.os.*;

/** Foreground satellite counts only; no satellite or position history retained. */
final class NativeV11Gnss {
    interface Sink{void accept(int total,int used);}
    private final Context ctx;
    private final Sink sink;
    private Api24 registration;
    NativeV11Gnss(Context ctx,Sink sink){this.ctx=ctx;this.sink=sink;}
    void start(){
        if(registration!=null||Build.VERSION.SDK_INT<24||ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;
        LocationManager manager=(LocationManager)ctx.getSystemService(Context.LOCATION_SERVICE);if(manager==null)return;
        Api24 candidate=new Api24(manager,sink);
        try{if(candidate.start())registration=candidate;}catch(RuntimeException ignored){}
    }
    void stop(){if(registration!=null){registration.stop();registration=null;}sink.accept(-1,-1);}
    private static final class Api24{
        final LocationManager manager;
        final Sink sink;
        final GnssStatus.Callback callback=new GnssStatus.Callback(){
            @Override public void onSatelliteStatusChanged(GnssStatus status){int used=0;for(int n=0;n<status.getSatelliteCount();n++)if(status.usedInFix(n))used++;sink.accept(status.getSatelliteCount(),used);}
            @Override public void onStopped(){sink.accept(-1,-1);}
        };
        Api24(LocationManager manager,Sink sink){this.manager=manager;this.sink=sink;}
        boolean start(){return manager.registerGnssStatusCallback(callback,new Handler(Looper.getMainLooper()));}
        void stop(){try{manager.unregisterGnssStatusCallback(callback);}catch(RuntimeException ignored){}}
    }
}
