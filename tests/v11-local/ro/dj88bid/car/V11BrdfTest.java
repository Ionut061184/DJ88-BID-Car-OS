package ro.dj88bid.car;
public final class V11BrdfTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("check "+(checks+1));checks++;}
    static boolean near(double a,double b){return Math.abs(a-b)<1e-7;}
    public static void main(String[] args){
        check(near(V11Brdf.linear(0),0));check(near(V11Brdf.linear(1),1));
        check(near(V11Brdf.linear(.04045),.00313080495));check(near(V11Brdf.srgb(.0031308),.040449936));
        for(int i=0;i<=255;i++)check(near(V11Brdf.srgb(V11Brdf.linear(i/255.0)),i/255.0));
        check(near(V11Brdf.distribution(1,1),1/Math.PI));check(V11Brdf.distribution(1,.2)>V11Brdf.distribution(1,.8));
        check(V11Brdf.radiance(0,1,1,1,.5,.5,0,1)==0);check(V11Brdf.radiance(1,0,1,1,.5,.5,0,1)==0);
        check(V11Brdf.radiance(1,1,1,1,.5,.5,1,0)==0);
        for(double r:new double[]{0,.04,.2,.5,1,Double.NaN})for(int j=0;j<=100;j++){
            double x=j/100.0,v=V11Brdf.radiance(x,x,x,x,r,.4,.7,.8);check(Double.isFinite(v)&&v>=0);
            int c=V11Brdf.channel(180,x,r,.7,.8);check(c>=0&&c<=255);
        }
        System.out.println("PASS "+checks+"/"+checks);
    }
}
