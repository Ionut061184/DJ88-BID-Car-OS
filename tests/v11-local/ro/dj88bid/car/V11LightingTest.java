package ro.dj88bid.car;
public final class V11LightingTest {
    private static int n;
    private static void check(boolean b){if(!b)throw new AssertionError("check "+(n+1));n++;}
    private static boolean near(double a,double b){return Math.abs(a-b)<1e-9;}
    public static void main(String[] args){
        check(near(V11Lighting.roughness(0),.04));check(near(V11Lighting.roughness(2),1));check(near(V11Lighting.roughness(Double.NaN),.35));
        check(V11Lighting.highlightWidth(.2)<V11Lighting.highlightWidth(.8));check(V11Lighting.highlightStrength(.8,.2)>V11Lighting.highlightStrength(.8,.8));check(near(V11Lighting.highlightStrength(0,.5),0));
        double[] a=V11Lighting.direction(0);check(near(a[0],0)&&near(a[1],-1));a=V11Lighting.direction(90);check(near(a[0],1)&&near(a[1],0));a=V11Lighting.direction(450);check(near(a[0],1)&&near(a[1],0));
        a=V11Lighting.direction(Double.NaN);check(near(Math.hypot(a[0],a[1]),1));
        check(near(V11Lighting.bevel(1,200,100),8));check(near(V11Lighting.bevel(0,200,100),0));check(near(V11Lighting.bevel(1,0,100),0));check(near(V11Lighting.bevel(1,Double.NaN,100),0));
        System.out.println("PASS "+n+"/"+n);
    }
}
