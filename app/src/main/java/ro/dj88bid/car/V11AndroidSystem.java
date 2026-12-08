package ro.dj88bid.car;
import android.bluetooth.BluetoothAdapter;
import android.content.*;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.provider.Settings;
/** Reads public device signals only; unknown when permission or hardware is absent. */
public final class V11AndroidSystem {
    private final Context ctx;
    public V11AndroidSystem(Context context){ctx=context;}
    public V11SystemSnapshot snapshot(){
        V11SystemSnapshot.State wifi=V11SystemSnapshot.State.UNKNOWN,bt=wifi;
        int battery=-1,scale=-1,brightness=-1,volume=-1,max=-1;
        try{WifiManager m=(WifiManager)ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);if(m!=null){int v=m.getWifiState();if(v==WifiManager.WIFI_STATE_ENABLED)wifi=V11SystemSnapshot.State.ON;else if(v==WifiManager.WIFI_STATE_DISABLED)wifi=V11SystemSnapshot.State.OFF;}}catch(RuntimeException ignored){}
        try{BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();if(a!=null){int state=a.getState();if(state==BluetoothAdapter.STATE_ON)bt=V11SystemSnapshot.State.ON;else if(state==BluetoothAdapter.STATE_OFF)bt=V11SystemSnapshot.State.OFF;}}catch(RuntimeException ignored){}
        try{Intent b=ctx.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(b!=null){battery=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);}}catch(RuntimeException ignored){}
        try{brightness=Settings.System.getInt(ctx.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,-1);}catch(RuntimeException ignored){}
        try{AudioManager a=(AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE);if(a!=null){volume=a.getStreamVolume(AudioManager.STREAM_MUSIC);max=a.getStreamMaxVolume(AudioManager.STREAM_MUSIC);}}catch(RuntimeException ignored){}
        return new V11SystemSnapshot(wifi,bt,battery,scale,brightness,volume,max);
    }
}
