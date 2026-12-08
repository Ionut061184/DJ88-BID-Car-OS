package ro.dj88bid.car;

/** Layer translation is independent of layer size. The container clips overflow.
 * At least min(10% of the container, half the layer) remains visible on each axis. */
public final class V11ContentPosition {
    private V11ContentPosition(){}
    private static double visible(double size){return Math.min(10,Math.max(0,size/2));}
    public static double clamp(double position,double size){
        double margin=visible(size);
        return Math.max(margin-size,Math.min(100-margin,position));
    }
    public static double nudge(double position,double size,int pixels,double containerPixels){
        if(!Double.isFinite(containerPixels)||containerPixels<=0)return position;
        return clamp(position+pixels*100.0/containerPixels,size);
    }
    public static boolean valid(double position,double size){
        return Double.isFinite(position)&&Double.isFinite(size)&&size>=0&&size<=100.01&&Math.abs(position-clamp(position,size))<=.011;
    }
}
