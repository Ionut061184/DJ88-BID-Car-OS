package ro.dj88bid.car;

/** Bounded lighting parameters for the optional 2D material renderer. */
public final class V11Lighting {
    private static double unit(double v,double fallback){return Double.isFinite(v)?Math.max(0,Math.min(1,v)):fallback;}
    public static double roughness(double v){return Math.max(.04,unit(v,.35));}
    public static double highlightWidth(double roughness){double r=roughness(roughness);return .06+.54*r*r;}
    public static double highlightStrength(double reflectivity,double roughness){double r=roughness(roughness);return unit(reflectivity,.65)*(1-.65*r);}
    public static double[] direction(double degrees){double a=Math.toRadians(Double.isFinite(degrees)?degrees%360:135);return new double[]{Math.sin(a),-Math.cos(a)};}
    public static double bevel(double depth,double width,double height){if(!Double.isFinite(width)||!Double.isFinite(height)||width<=0||height<=0)return 0;return Math.min(width,height)*.08*unit(depth,.35);}
    private V11Lighting(){}
}
