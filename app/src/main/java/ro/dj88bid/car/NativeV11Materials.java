package ro.dj88bid.car;
import android.graphics.*;
import org.json.JSONObject;

/** Optional resolution-independent 2D material approximation; not a PBR renderer. */
final class NativeV11Materials {
    static boolean draw(Canvas c,RectF r,Path path,JSONObject shape){
        String material=shape.optString("material","original");
        if(!material.equals("glass")&&!material.equals("titanium")&&!material.equals("metal"))return false;
        if(r.width()<=0||r.height()<=0)return true;
        float strength=(float)V11ShapeGeometry.bound(shape.optDouble("reflection",65),65,0,100)/100f;
        int opacity=Math.round((float)V11ShapeGeometry.bound(shape.optDouble("alpha",100),100,0,100)*2.55f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
        int[] colors;
        if(material.equals("glass"))colors=new int[]{0x90465d70,0x68101820,0x4c0a1119,0x801e303d};
        else if(material.equals("titanium"))colors=new int[]{0xff58636d,0xff202932,0xff10161c,0xff343e47};
        else colors=new int[]{0xffc7cfd5,0xff626d75,0xff29323a,0xff8e9ba3};
        double f0=material.equals("glass")?0.04:material.equals("titanium")?0.55:0.72;
        float edge=(float)V11RenderPolicy.fresnel(f0,0.20);
        c.save();c.clipPath(path);
        p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,colors,new float[]{0,.25f,.72f,1},Shader.TileMode.CLAMP));p.setAlpha(opacity);c.drawRect(r,p);
        p.setShader(new LinearGradient(r.left,r.top,r.left+r.width()*.18f,r.bottom,new int[]{0x90ffffff,0x16ffffff,0x00ffffff,0x00ffffff,0x38ffffff},new float[]{0,.12f,.29f,.80f,1},Shader.TileMode.CLAMP));p.setAlpha(Math.round(opacity*strength));c.drawRect(r,p);
        p.setShader(new RadialGradient(r.left+r.width()*.28f,r.top+r.height()*.10f,Math.max(1,Math.max(r.width(),r.height())*.75f),new int[]{0x55d3eaff,0x00d3eaff},null,Shader.TileMode.CLAMP));p.setAlpha(Math.round(opacity*strength));c.drawRect(r,p);
        p.setShader(new LinearGradient(r.left,r.top,r.left,r.bottom,new int[]{0xffd9e8ef,0xff586673,0xff14191f,0xff82939e},new float[]{0,.15f,.60f,1},Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,Math.min(r.width(),r.height())*.022f));p.setAlpha(Math.round(opacity*strength*edge));c.drawPath(path,p);
        c.restore();return true;
    }
    private NativeV11Materials(){}
}
