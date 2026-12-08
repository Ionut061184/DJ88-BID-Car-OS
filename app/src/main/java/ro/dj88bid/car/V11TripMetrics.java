package ro.dj88bid.car;

/** Session-only statistics, no location history. Time is monotonic, not wall-clock. */
public final class V11TripMetrics {
    private long last=-1, moving, stopped;
    private double lastSpeed, distance, max;
    private boolean observed;
    public void invalidateFix(){ last=-1; }
    public void reset(){last=-1; moving=stopped=0; lastSpeed=distance=max=0; observed=false;}
    public boolean accept(long elapsedMs,double metresPerSecond){
        if(elapsedMs<0||!Double.isFinite(metresPerSecond)||metresPerSecond<0||metresPerSecond>100){invalidateFix();return false;}
        if(last>=0&&elapsedMs<=last){invalidateFix();return false;}
        if(last>=0){long dt=elapsedMs-last;
            if(dt<=4000){double mean=(lastSpeed+metresPerSecond)/2;
                distance+=mean*dt/1000;
                if(mean>0.3)moving+=dt;else stopped+=dt;
            }
        }
        max=Math.max(max,metresPerSecond); observed=true;last=elapsedMs;lastSpeed=metresPerSecond;return true;
    }
    public boolean observed(){return observed;}
    public double distanceKm(){return observed?distance/1000:Double.NaN;}
    public double maximumKmh(){return observed?max*3.6:Double.NaN;}
    public double averageKmh(){long total=totalMs();return total>0?distance/total*3600:Double.NaN;}
    public long movingMs(){return moving;}
    public long stoppedMs(){return stopped;}
    public long totalMs(){return moving+stopped;}
}
