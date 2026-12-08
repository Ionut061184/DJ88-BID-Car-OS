package ro.dj88bid.car;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Only an opt-in foreground event pulse; no notification content, identifiers or history. */
public final class V11MediaAccessService extends NotificationListenerService {
    private static volatile boolean connected,enabled;
    private static volatile long lastPulse;
    static void eventEnabled(boolean value){enabled=value;lastPulse=0;}
    static boolean eventAvailable(){return connected;}
    static boolean eventActive(){long t=lastPulse;return enabled&&connected&&t>0&&SystemClock.elapsedRealtime()-t<3000;}
    @Override public void onListenerConnected(){super.onListenerConnected();connected=true;lastPulse=0;}
    @Override public void onListenerDisconnected(){connected=false;lastPulse=0;super.onListenerDisconnected();}
    @Override public void onNotificationPosted(StatusBarNotification ignored){if(enabled&&connected)lastPulse=SystemClock.elapsedRealtime();}
    @Override public void onDestroy(){connected=false;lastPulse=0;super.onDestroy();}
}
