package ro.dj88bid.car;
public final class V11BackdropMathTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("check "+(checks+1));checks++;}
    static boolean near(double a,double b){return Math.abs(a-b)<1e-8;}
    public static void main(String[] args){
        check(near(V11BackdropMath.magnification(0,2),1));
        check(near(V11BackdropMath.magnification(1,1),1));
        check(near(V11BackdropMath.magnification(1,2),1.18));
        check(near(V11BackdropMath.offset(300,1,2),12));
        check(near(V11BackdropMath.offset(100,1,2),4));
        check(near(V11BackdropMath.offset(100,1,1),0));
        check(V11BackdropMath.reflectionAlpha(1,1,true)==48);
        check(V11BackdropMath.reflectionAlpha(1,1,false)==30);
        check(V11BackdropMath.reflectionAlpha(0,1,true)==0);
        for(double s:new double[]{0,1,100,720,Double.NaN})for(int j=0;j<=100;j++){
            double x=j/100.0;
            double z=V11BackdropMath.magnification(x,1+x);check(z>=1&&z<=1.18);
            double o=V11BackdropMath.offset(s,x,1+x);check(o>=0&&o<=12.000001);
            float p=V11BackdropMath.grainPeriod(s,x);check(p>=2&&p<=8);
        }
        System.out.println("PASS "+checks+"/"+checks);
    }
}
