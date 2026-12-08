package ro.dj88bid.car;
import android.os.Handler;
import android.os.Looper;
import android.view.FrameMetrics;
import android.view.Window;
import java.util.Arrays;
import java.util.Locale;

/** Reports measured completed Android frames, not a synthetic FPS prediction. API 24+. */
final class NativeV11FrameMonitor {
    private final Window window;
    private final long budget;
    private final long[] recent=new long[240];
    private int count,index;
    private long droppedReports;
    private boolean listening;
    private final Window.OnFrameMetricsAvailableListener listener=(w,m,dropped)->{
        long n=m.getMetric(FrameMetrics.TOTAL_DURATION);
        if(n>0){recent[index]=n;index=(index+1)%recent.length;count=Math.min(count+1,recent.length);}
        droppedReports+=Math.max(0,dropped);
    };
    NativeV11FrameMonitor(Window w,float refresh){window=w;budget=(long)(1e9/(Float.isFinite(refresh)&&refresh>=24?refresh:60));}
    void start(){if(listening)return;count=0;index=0;droppedReports=0;try{window.addOnFrameMetricsAvailableListener(listener,new Handler(Looper.getMainLooper()));listening=true;}catch(RuntimeException ignored){}}
    void stop(){if(!listening)return;try{window.removeOnFrameMetricsAvailableListener(listener);}catch(RuntimeException ignored){}listening=false;}
    String report(){
        if(count==0)return "Nu există încă măsurători de cadre.";
        long[] samples=Arrays.copyOf(recent,count);Arrays.sort(samples);int slow=0;for(long n:samples)if(n>budget)slow++;
        return String.format(Locale.ROOT,"Cadre măsurate: %d\nBuget cadru: %.2f ms\nMediană: %.2f ms\nP95: %.2f ms\nPeste buget: %d\nRapoarte pierdute: %d\nDurata cadrelor desenate, nu FPS continuu.",count,budget/1e6,samples[(count-1)/2]/1e6,samples[(int)Math.ceil(count*.95)-1]/1e6,slow,droppedReports);
    }
}
