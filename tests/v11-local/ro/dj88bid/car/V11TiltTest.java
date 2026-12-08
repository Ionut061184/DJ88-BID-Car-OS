package ro.dj88bid.car;
public final class V11TiltTest {
    public static void main(String[] args){
        double[][] cases={{0,0,0},{12,10,2},{-12,-10,-2},{179,-179,-2},{-179,179,2},{360,0,0},{-360,0,0},{180,0,-180},{0,180,-180},{720,10,-10}};
        int n=0;for(double[] c:cases){if(Math.abs(V11Tilt.relative(c[0],c[1])-c[2])>1e-9)throw new AssertionError();n++;}
        if(!Double.isNaN(V11Tilt.relative(Double.NaN,0)))throw new AssertionError();n++;
        if(!Double.isNaN(V11Tilt.relative(0,Double.POSITIVE_INFINITY)))throw new AssertionError();n++;
        System.out.println("PASS "+n+"/"+n);
    }
}
