package ro.dj88bid.car;

/** Experimental isotropic GGX/Smith/Schlick direct-light model, in linear RGB. */
public final class V11Brdf {
    private static double unit(double v){return Double.isFinite(v)?Math.max(0,Math.min(1,v)):0;}
    public static double linear(double s){s=unit(s);return s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4);}
    public static double srgb(double l){l=unit(l);return l<=.0031308?12.92*l:1.055*Math.pow(l,1/2.4)-.055;}
    public static double distribution(double nh,double rough){double a=Math.pow(Math.max(.04,unit(rough)),2),a2=a*a,n=unit(nh),d=n*n*(a2-1)+1;return a2/(Math.PI*d*d);}
    private static double smith(double n,double a2){return n<=0?0:2*n/(n+Math.sqrt(a2+(1-a2)*n*n));}
    public static double radiance(double nl,double nv,double nh,double vh,double rough,double base,double metallic,double reflection){
        nl=unit(nl);nv=unit(nv);if(nl==0||nv==0)return 0;
        base=unit(base);metallic=unit(metallic);reflection=unit(reflection);
        double a=Math.pow(Math.max(.04,unit(rough)),2),a2=a*a;
        double f0=.04*(1-metallic)+base*metallic;
        double f=f0+(1-f0)*Math.pow(1-unit(vh),5);
        double spec=distribution(nh,rough)*smith(nl,a2)*smith(nv,a2)*f/(4*nl*nv);
        double diffuse=(1-f)*(1-metallic)*base/Math.PI;
        return nl*(diffuse+reflection*spec);
    }
    public static int channel(int base,double t,double rough,double metallic,double reflection){
        double angle=(unit(t)-.5)*Math.PI*.75;
        double nl=Math.max(0,Math.cos(angle-.35)),nv=Math.max(0,Math.cos(angle));
        double nh=Math.max(0,Math.cos(angle-.175)),vh=Math.cos(.175);
        double b=linear(Math.max(0,Math.min(255,base))/255.0);
        double light=.25*b+radiance(nl,nv,nh,vh,rough,b,metallic,reflection);
        return (int)Math.round(255*srgb(light));
    }
    private V11Brdf(){}
}
