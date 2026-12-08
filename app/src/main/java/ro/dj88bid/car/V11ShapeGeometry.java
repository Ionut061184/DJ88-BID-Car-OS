package ro.dj88bid.car;

/** V11 CSS elliptical corner geometry, independent of Android. */
public final class V11ShapeGeometry {
    public static double bound(double value,double fallback,double min,double max){
        return Double.isFinite(value)?Math.max(min,Math.min(max,value)):fallback;
    }
    public static float[] radii(String preset,float w,float h,double[] corners){
        w=Math.max(0,w);h=Math.max(0,h);float[] r=new float[8];
        for(int j=0;j<4;j++){
            double percent=0;
            switch(preset){
                case "round":percent=50;break;
                case "soft":percent=18;break;
                case "pill":r[2*j]=r[2*j+1]=Math.min(w,h)/2;continue;
                case "left":percent=j==0||j==3?50:0;break;
                case "right":percent=j==1||j==2?50:0;break;
                case "top":percent=j<2?50:0;break;
                case "bottom":percent=j>=2?50:0;break;
                case "custom":percent=bound(corners!=null&&j<corners.length?corners[j]:20,20,0,100);break;
            }
            r[2*j]=(float)(w*percent/100);r[2*j+1]=(float)(h*percent/100);
        }
        float scale=1;
        float[] sums={r[0]+r[2],r[6]+r[4],r[1]+r[7],r[3]+r[5]};
        for(int j=0;j<4;j++)if(sums[j]>0)scale=Math.min(scale,(j<2?w:h)/sums[j]);
        for(int j=0;j<8;j++)r[j]*=scale;
        return r;
    }
    public static float[] gradient(float w,float h,double angle){
        double rad=Math.toRadians(bound(angle,135,0,360)),x=Math.sin(rad),y=-Math.cos(rad);
        double extent=(Math.abs(x)*w+Math.abs(y)*h)/2;
        return new float[]{(float)(w/2-x*extent),(float)(h/2-y*extent),(float)(w/2+x*extent),(float)(h/2+y*extent)};
    }
    private V11ShapeGeometry(){}
}
