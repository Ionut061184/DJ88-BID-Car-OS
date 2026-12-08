package ro.dj88bid.car;
public final class V11SpeedSamplesTest {
    static int n;
    static void check(boolean b){if(!b)throw new AssertionError("check "+(n+1));n++;}
    static boolean near(double a,double b){return Math.abs(a-b)<1e-6;}
    public static void main(String[] args){
        V11SpeedSamples s=new V11SpeedSamples();
        check(Double.isNaN(s.result("c_0_60_time")));
        s.accept(0,0);s.accept(1000,10);s.accept(2000,20);s.accept(3000,30);s.accept(4000,40);s.accept(5000,50);
        check(near(s.result("c_0_60_time"),60/36.0));check(near(s.result("c_0_100_time"),100/36.0));check(near(s.result("c_0_150_time"),150/36.0));check(near(s.acceleration(),10));
        for(int k=6;k<=11;k++)s.accept(k*1000,50);
        check(near(s.result("c_1_4_time"),5+(402.336-125)/50));
        s.invalidate();check(Double.isNaN(s.acceleration()));check(near(s.result("c_0_60_time"),60/36.0));
        s.reset();check(Double.isNaN(s.result("c_0_100_time")));
        s.accept(0,10);s.accept(1000,30);check(Double.isNaN(s.result("c_0_100_time")));
        s.accept(2000,0);s.accept(4000,30);check(Double.isNaN(s.result("c_0_100_time")));
        s.accept(5000,0);s.accept(6000,30);check(near(s.result("c_0_100_time"),100/108.0));
        s.accept(6000,40);check(Double.isNaN(s.acceleration()));s.accept(7000,Double.NaN);check(Double.isNaN(s.acceleration()));
        check(Double.isNaN(s.result("unknown")));
        System.out.println("PASS "+n+"/"+n);
    }
}
