package ro.dj88bid.car;

/** Passive GPS estimates, not certified performance timing. No stored coordinates. */
public final class V11SpeedSamples {
    private long last=-1;
    private double speed, start=-1, distance, t60=Double.NaN,t100=Double.NaN,t150=Double.NaN,tQuarter=Double.NaN, acceleration=Double.NaN;
    private boolean armed, active;
    private static final double QUARTER=402.336;
    public void reset(){invalidate();t60=t100=t150=tQuarter=Double.NaN;}
    public void invalidate(){last=-1;armed=active=false;start=-1;distance=0;acceleration=Double.NaN;}
    public void accept(long ms,double v){
        if(ms<0||!Double.isFinite(v)||v<0||v>100){invalidate();return;}
        if(last>=0&&(ms<=last||ms-last>1000)){invalidate();}
        if(last<0){last=ms;speed=v;armed=v<=.3;return;}
        double dt=(ms-last)/1000.0;acceleration=(v-speed)/dt;
        if(v<=.3){active=false;armed=true;distance=0;start=-1;}
        else if(armed&&!active&&speed<=.3){active=true;armed=false;start=last;distance=0;t60=t100=t150=tQuarter=Double.NaN;}
        if(active){
            double elapsed=(last-start)/1000.0;
            t60=cross(t60,60/3.6,speed,v,elapsed,dt);
            t100=cross(t100,100/3.6,speed,v,elapsed,dt);
            t150=cross(t150,150/3.6,speed,v,elapsed,dt);
            double increment=(speed+v)*dt/2;
            if(Double.isNaN(tQuarter)&&distance<QUARTER&&distance+increment>=QUARTER&&increment>0){
                double lo=0,hi=dt;for(int n=0;n<32;n++){double mid=(lo+hi)/2,travel=speed*mid+(v-speed)*mid*mid/(2*dt);if(travel<QUARTER-distance)lo=mid;else hi=mid;}tQuarter=elapsed+(lo+hi)/2;
            }
            distance+=increment;
        }
        last=ms;speed=v;
    }
    private static double cross(double prior,double target,double a,double b,double elapsed,double dt){return Double.isNaN(prior)&&a<target&&b>=target&&b>a?elapsed+dt*(target-a)/(b-a):prior;}
    public double result(String id){switch(id){case "c_0_60_time":return t60;case "c_0_100_time":return t100;case "c_0_150_time":return t150;case "c_1_4_time":return tQuarter;default:return Double.NaN;}}
    public double acceleration(){return acceleration;}
}
