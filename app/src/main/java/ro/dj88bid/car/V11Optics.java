package ro.dj88bid.car;

/** Bounded optical parameters and display tone mapping for experimental materials. */
public final class V11Optics {
    private static double bound(double x,double fallback,double lo,double hi){return Double.isFinite(x)?Math.max(lo,Math.min(hi,x)):fallback;}
    public static double dielectric(double cosine,double incident,double transmitted){
        double c=bound(cosine,1,0,1),n1=bound(incident,1,1,3),n2=bound(transmitted,1.5,1,3);
        if(n1==n2)return 0;
        double sin2=(n1/n2)*(n1/n2)*(1-c*c);if(sin2>=1)return 1;
        double ct=Math.sqrt(Math.max(0,1-sin2));
        double rs=(n1*c-n2*ct)/(n1*c+n2*ct),rp=(n2*c-n1*ct)/(n2*c+n1*ct);
        return (rs*rs+rp*rp)/2;
    }
    public static double transmission(double cosine,double ior,double absorption,double thickness){
        double c=bound(cosine,1,.05,1);double f=dielectric(c,1,ior);
        return (1-f)*Math.exp(-bound(absorption,.2,0,8)*bound(thickness,.5,0,4)/c);
    }
    public static double toneMap(double radiance,double ev){
        double x=bound(radiance,0,0,1e9)*Math.pow(2,bound(ev,0,-4,4));
        return x/(1+x);
    }
    public static int channel(int base,double t,double rough,double metallic,double reflection,double ambient,double ev){
        double angle=(bound(t,.5,0,1)-.5)*Math.PI*.75;
        double nl=Math.max(0,Math.cos(angle-.35)),nv=Math.max(0,Math.cos(angle));
        double nh=Math.max(0,Math.cos(angle-.175)),vh=Math.cos(.175);
        double b=V11Brdf.linear(bound(base,0,0,255)/255.0);
        double light=bound(ambient,.25,0,1)*b+V11Brdf.radiance(nl,nv,nh,vh,rough,b,metallic,reflection);
        return (int)Math.round(255*V11Brdf.srgb(toneMap(light,ev)));
    }
    public static int opacity(double t,double ior,double absorption,double thickness){
        double angle=(bound(t,.5,0,1)-.5)*Math.PI*.75;
        return (int)Math.round(255*(1-transmission(Math.cos(angle),ior,absorption,thickness)));
    }
    private V11Optics(){}
}
