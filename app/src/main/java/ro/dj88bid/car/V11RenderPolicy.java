package ro.dj88bid.car;

public final class V11RenderPolicy {
    private static final long MIB=1024L*1024L;
    public static int cacheBudget(long heapBytes){
        return (int)Math.max(4*MIB,Math.min(48*MIB,heapBytes/6));
    }
    public static double fresnel(double f0,double cosine){
        double base=clamp(f0,0.04),c=clamp(cosine,1);
        double x=1-c;return base+(1-base)*x*x*x*x*x;
    }
    private static double clamp(double value,double fallback){return Double.isFinite(value)?Math.max(0,Math.min(1,value)):fallback;}
    private V11RenderPolicy(){}
}
