package ro.dj88bid.car;
public final class V11OpticsTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("check "+(checks+1));checks++;}
    static boolean near(double a,double b){return Math.abs(a-b)<1e-9;}
    public static void main(String[] args){
        check(near(V11Optics.dielectric(1,1,1.5),.04));
        check(near(V11Optics.dielectric(0,1,1.5),1));
        check(near(V11Optics.dielectric(.5,1.5,1),1));
        check(near(V11Optics.dielectric(0,1,1),0));
        check(near(V11Optics.transmission(1,1.5,0,1),.96));
        check(V11Optics.transmission(1,1.5,.4,2)<V11Optics.transmission(1,1.5,.4,1));
        check(V11Optics.transmission(1,1.5,.8,1)<V11Optics.transmission(1,1.5,.4,1));
        check(near(V11Optics.toneMap(1,0),.5));check(near(V11Optics.toneMap(1,1),2.0/3));
        check(near(V11Optics.toneMap(Double.NaN,0),0));
        for(double r:new double[]{.04,.2,.5,1})for(int j=0;j<=100;j++){
            double x=j/100.0;
            double t=V11Optics.transmission(x,1.5,.4,1);check(Double.isFinite(t)&&t>=0&&t<=1);
            int a=V11Optics.opacity(x,1.5,.4,1);check(a>=0&&a<=255);
            int c=V11Optics.channel(180,x,r,.7,.8,.25,1);check(c>=0&&c<=255);
        }
        System.out.println("PASS "+checks+"/"+checks);
    }
}
