package ro.dj88bid.car;

/** Bounded screen-space optical sampling, not ray tracing. */
public final class V11BackdropMath {
    private static double unit(double v){return Double.isFinite(v)?Math.max(0,Math.min(1,v)):0;}
    public static double magnification(double strength,double ior){
        double index=Double.isFinite(ior)?Math.max(1,Math.min(2,ior)):1;
        return 1+.18*unit(strength)*(index-1);
    }
    public static double offset(double size,double strength,double ior){
        if(!Double.isFinite(size)||size<=0)return 0;
        return Math.min(12,size*.04)*unit(strength)*(magnification(1,ior)-1)/.18;
    }
    public static int reflectionAlpha(double strength,double opacity,boolean metal){
        return (int)Math.round((metal?48:30)*unit(strength)*unit(opacity));
    }
    public static float grainPeriod(double size,double density){
        if(!Double.isFinite(size)||size<=0)return 2;
        return (float)Math.max(2,Math.min(8,size/(24+48*unit(density))));
    }
    private V11BackdropMath(){}
}
