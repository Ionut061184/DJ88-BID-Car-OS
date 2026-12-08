package ro.dj88bid.car;
import android.content.ComponentName;
import android.content.pm.*;
import java.util.*;

/** Manifest-derived candidates, never a claim of OEM privilege or successful embedding. */
final class NativeV11OemApps {
    static final String[][] CANDIDATES={
        {"Radio FM","com.android.fmradio.ext","com.android.fmradio.FmMainActivity"},
        {"Bluetooth auto","com.qf.bluetooth","com.qf.bluetooth.BluetoothActivity"},
        {"Bluetooth muzică","com.qf.bluetooth","com.qf.bluetooth.MusicActivity"},
        {"DSP / egalizator","com.qf.soundeffect","com.qf.soundeffect.SoundActivity"},
        {"Muzică OEM","com.qf.musicplayer","com.qf.musicplayer.ui.MainActivity"},
        {"Setări auto","com.qf.carsettings","com.qf.carsettings.activity.CommonSettingsActivity"},
        {"CANBUS","com.qf.vehicle","com.qf.vehicle.activities.VehicleMainActivity"}
    };
    static ComponentName component(String[] candidate){return new ComponentName(candidate[1],candidate[2]);}
    static boolean available(PackageManager pm,String[] candidate){
        try{ActivityInfo a=pm.getActivityInfo(component(candidate),0);return a.exported&&a.enabled&&a.applicationInfo.enabled&&(a.permission==null||a.permission.isEmpty());}
        catch(PackageManager.NameNotFoundException|RuntimeException ex){return false;}
    }
    static ComponentName resolve(PackageManager pm,String target){
        for(String[] row:CANDIDATES){ComponentName c=component(row);if(c.flattenToString().equals(target)&&available(pm,row))return c;}return null;
    }
    private NativeV11OemApps(){}
}
