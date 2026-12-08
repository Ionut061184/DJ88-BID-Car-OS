package ro.dj88bid.car;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;

/** One live SDK map in an explicitly opened Smart Container. No WebView or invented fix. */
final class NativeV11Map extends FrameLayout {
    private final MapView view;
    private final TextView status;
    private GoogleMap map;
    private Marker position;
    private boolean closed,loaded,follow=true,gestures;
    private Location last;
    private final String mode;
    static String unavailable(Context c){
        try{
            String key=c.getPackageManager().getApplicationInfo(c.getPackageName(),PackageManager.GET_META_DATA).metaData.getString("com.google.android.geo.API_KEY","");
            if(key.isEmpty()||key.equals("BID_KEY_NOT_CONFIGURED"))return "Configurarea SDK Maps nu este disponibilă în acest APK.";
            if(GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(c)!=0)return "Serviciile Google Maps nu sunt disponibile pe dispozitiv.";
            return "";
        }catch(Exception e){return "SDK Maps indisponibil.";}
    }
    NativeV11Map(Context c,String mode,Runnable close){
        super(c);this.mode=mode;setBackgroundColor(Color.BLACK);
        view=new MapView(c,new GoogleMapOptions().mapType(GoogleMap.MAP_TYPE_NORMAL).compassEnabled(true).zoomControlsEnabled(false));
        addView(view,new LayoutParams(-1,-1));
        status=new TextView(c);status.setTextColor(Color.WHITE);status.setBackgroundColor(0xa0000000);status.setText("Se inițializează harta…");
        status.setPadding(8,4,8,4);addView(status,new LayoutParams(-1,-2,Gravity.TOP));
        LinearLayout bar=new LinearLayout(c);bar.setGravity(Gravity.END);
        Button center=new Button(c);center.setText("GPS");center.setOnClickListener(v->{if(gestures){follow=true;updateCamera();}});
        Button exit=new Button(c);exit.setText("✕");exit.setContentDescription("Închide harta");exit.setOnClickListener(v->close.run());
        bar.addView(center);bar.addView(exit);
        LayoutParams buttons=new LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);buttons.topMargin=(int)(28*c.getResources().getDisplayMetrics().density);addView(bar,buttons);
        try{
            view.onCreate(new Bundle());view.onStart();view.onResume();
            view.getMapAsync(g->{if(closed)return;map=g;g.setMapType("satellite".equals(mode)?GoogleMap.MAP_TYPE_SATELLITE:"hybrid".equals(mode)?GoogleMap.MAP_TYPE_HYBRID:"terrain".equals(mode)?GoogleMap.MAP_TYPE_TERRAIN:GoogleMap.MAP_TYPE_NORMAL);
                g.getUiSettings().setMapToolbarEnabled(false);g.getUiSettings().setAllGesturesEnabled(gestures);
                g.setOnCameraMoveStartedListener(reason->{if(reason==GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE)follow=false;});
                g.setOnMapLoadedCallback(()->{if(!closed){loaded=true;updateStatus();}});
                updateCamera();updateStatus();
            });
        }catch(RuntimeException e){release();throw e;}
    }
    void sync(Location fix,boolean parked){
        if(closed)return;
        gestures=parked;
        if(map!=null)map.getUiSettings().setAllGesturesEnabled(parked);
        if(!parked)follow=true;
        last=fix==null?null:new Location(fix);
        updateCamera();updateStatus();
    }
    private void updateCamera(){
        if(map==null)return;
        if(last==null){if(position!=null){position.remove();position=null;}return;}
        LatLng point=new LatLng(last.getLatitude(),last.getLongitude());
        if(position==null){position=map.addMarker(new MarkerOptions().position(point).title("Poziție GPS"));if(follow)map.moveCamera(CameraUpdateFactory.newLatLngZoom(point,16));}
        else {position.setPosition(point);if(follow)map.moveCamera(CameraUpdateFactory.newLatLng(point));}
    }
    private void updateStatus(){status.setText(map==null?"Se inițializează harta…":!loaded?"Se încarcă harta · verifică internetul":last==null?"GPS indisponibil · fără poziție":gestures?"GPS · hartă interactivă":"GPS · gesturi dezactivate");}
    void lowMemory(){if(!closed)view.onLowMemory();}
    void release(){if(closed)return;closed=true;last=null;position=null;map=null;try{view.onPause();view.onStop();view.onDestroy();}catch(RuntimeException ignored){}}
}
