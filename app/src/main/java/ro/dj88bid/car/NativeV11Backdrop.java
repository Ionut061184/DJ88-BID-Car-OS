package ro.dj88bid.car;
import android.graphics.*;
import org.json.JSONObject;

/** Optional affine lens and wallpaper reflection. No offscreen framebuffer or pixel copies. */
final class NativeV11Backdrop {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix=new Matrix();
    private Bitmap source;
    private BitmapShader shader;
    private final RectF target=new RectF();
    private int tint;
    void set(Bitmap bitmap,RectF dst,int tint){
        if(source!=bitmap){source=bitmap;shader=bitmap==null?null:new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);}
        target.set(dst);this.tint=tint;
    }
    private boolean ready(JSONObject s){return shader!=null&&source!=null&&target.width()>0&&target.height()>0&&s.optString("fill").equals("material");}
    private void resetMatrix(){matrix.setRectToRect(new RectF(0,0,source.getWidth(),source.getHeight()),target,Matrix.ScaleToFit.FILL);}
    private void draw(Canvas c,Path path,int alpha){
        shader.setLocalMatrix(matrix);paint.setShader(shader);paint.setColor(Color.WHITE);paint.setAlpha(alpha);c.drawPath(path,paint);paint.setShader(null);
    }
    void refract(Canvas c,RectF r,Path path,JSONObject s){
        if(!ready(s)||!s.optString("material").equals("glass")||!s.optBoolean("backdropLens",false))return;
        double amount=V11ShapeGeometry.bound(s.optDouble("lensStrength",40),40,0,100)/100;
        double ior=1+V11ShapeGeometry.bound(s.optDouble("ior",50),50,0,100)/100;
        float z=(float)V11BackdropMath.magnification(amount,ior);
        if(z<=1)return;
        float offset=(float)V11BackdropMath.offset(Math.min(r.width(),r.height()),amount,ior);
        double[] direction=V11Lighting.direction(s.optDouble("lightAngle",135));
        resetMatrix();matrix.postScale(z,z,r.centerX(),r.centerY());matrix.postTranslate((float)direction[0]*offset,(float)direction[1]*offset);
        int alpha=Math.round((float)V11ShapeGeometry.bound(s.optDouble("alpha",100),100,0,100)*2.55f);
        if(alpha<=0)return;
        draw(c,path,alpha);
        if(Color.alpha(tint)>0){paint.setColor(tint);paint.setAlpha(Math.round(Color.alpha(tint)*alpha/255f));c.drawPath(path,paint);}
    }
    void reflect(Canvas c,RectF r,Path path,JSONObject s){
        if(!ready(s)||!s.optBoolean("wallReflection",false))return;
        String material=s.optString("material");boolean metal=material.equals("metal")||material.equals("titanium");
        if(!metal&&!material.equals("glass"))return;
        double strength=V11ShapeGeometry.bound(s.optDouble("reflection",65),65,0,100)/100;
        double opacity=V11ShapeGeometry.bound(s.optDouble("alpha",100),100,0,100)/100;
        int alpha=V11BackdropMath.reflectionAlpha(strength,opacity,metal);if(alpha==0)return;
        resetMatrix();matrix.postScale(-1,1,r.centerX(),r.centerY());draw(c,path,alpha);
    }
}
