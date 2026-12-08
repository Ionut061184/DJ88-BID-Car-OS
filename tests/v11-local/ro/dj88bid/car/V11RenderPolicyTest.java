package ro.dj88bid.car;

public final class V11RenderPolicyTest {
    private static int checks;
    private static void check(boolean value){if(!value)throw new AssertionError("check "+(checks+1));checks++;}
    private static boolean near(double a,double b){return Math.abs(a-b)<1e-9;}
    public static void main(String[] args){
        long m=1024L*1024;
        check(V11RenderPolicy.cacheBudget(16*m)==4*m);
        check(V11RenderPolicy.cacheBudget(96*m)==16*m);
        check(V11RenderPolicy.cacheBudget(192*m)==32*m);
        check(V11RenderPolicy.cacheBudget(512*m)==48*m);
        check(near(V11RenderPolicy.fresnel(.04,1),.04));
        check(near(V11RenderPolicy.fresnel(.04,0),1));
        check(near(V11RenderPolicy.fresnel(.04,.5),.07));
        check(V11RenderPolicy.fresnel(.04,.2)>V11RenderPolicy.fresnel(.04,.8));
        check(near(V11RenderPolicy.fresnel(Double.NaN,Double.NaN),.04));
        check(near(V11RenderPolicy.fresnel(-1,2),0));
        check(near(V11RenderPolicy.fresnel(.9,-1),1));
        System.out.println("PASS "+checks+"/"+checks);
    }
}
