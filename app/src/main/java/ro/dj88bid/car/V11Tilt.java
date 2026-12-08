package ro.dj88bid.car;
public final class V11Tilt {
    public static double relative(double angle,double zero){
        if(!Double.isFinite(angle)||!Double.isFinite(zero))return Double.NaN;
        double delta=(angle%360-zero%360)%360;
        if(delta>=180)delta-=360;if(delta< -180)delta+=360;return delta;
    }
    private V11Tilt(){}
}
