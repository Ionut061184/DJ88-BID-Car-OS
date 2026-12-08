package ro.dj88bid.car;
import android.graphics.*;
import org.json.JSONObject;

/** Optional resolution-independent 2D material approximation; not a PBR renderer. */
final class NativeV11Materials {
    private static final android.util.LruCache<String,int[]> LUT=new android.util.LruCache<>(64);
    private static int clamp(int x,int lo,int hi){return Math.max(lo,Math.min(hi,x));}
    private static int[] stops(String material,JSONObject shape){
        int rough=clamp(shape.optInt("roughness",35),4,100),reflection=clamp(shape.optInt("reflection",65),0,100);
        int ambient=clamp(shape.optInt("ambient",25),0,100),exposure=clamp(shape.optInt("exposure",40),0,80);
        int ior=clamp(shape.optInt("ior",50),0,100),absorb=clamp(shape.optInt("absorption",20),0,100),depth=clamp(shape.optInt("opticalDepth",50),0,100);
        String key=material+":"+rough+":"+reflection+":"+ambient+":"+exposure+":"+ior+":"+absorb+":"+depth;
        int[] found=LUT.get(key);if(found!=null)return found;
        int base=material.equals("glass")?0x90465d70:material.equals("titanium")?0xff58636d:0xffc7cfd5;
        boolean glass=material.equals("glass");double metal=glass?0:1;
        int[] stops=new int[65];for(int j=0;j<stops.length;j++){
            double t=j/(double)(stops.length-1);
            int alpha=glass?V11Optics.opacity(t,1+ior/100.0,absorb/25.0,depth/50.0):255;
            stops[j]=Color.argb(alpha,
                V11Optics.channel(Color.red(base),t,rough/100.0,metal,reflection/100.0,ambient/100.0,(exposure-40)/10.0),
                V11Optics.channel(Color.green(base),t,rough/100.0,metal,reflection/100.0,ambient/100.0,(exposure-40)/10.0),
                V11Optics.channel(Color.blue(base),t,rough/100.0,metal,reflection/100.0,ambient/100.0,(exposure-40)/10.0));
        }
        LUT.put(key,stops);return stops;
    }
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
        double rough=V11Lighting.roughness(shape.optDouble("roughness",35)/100);
        float highlight=(float)V11Lighting.highlightStrength(strength,rough);
        float band=(float)V11Lighting.highlightWidth(rough);
        double[] direction=V11Lighting.direction(shape.optDouble("lightAngle",135));
        float half=(float)(Math.abs(direction[0])*r.width()+Math.abs(direction[1])*r.height())/2;
        float lx=r.centerX()-(float)direction[0]*half,ly=r.centerY()-(float)direction[1]*half;
        float rx=r.centerX()+(float)direction[0]*half,ry=r.centerY()+(float)direction[1]*half;
        float bevel=(float)V11Lighting.bevel(shape.optDouble("depth",35)/100,r.width(),r.height());
        c.save();c.clipPath(path);
        if(shape.optBoolean("experimentalGGX",false)){
            int[] stops=stops(material,shape);
            p.setShader(new LinearGradient(lx,ly,rx,ry,stops,null,Shader.TileMode.CLAMP));p.setAlpha(opacity);c.drawRect(r,p);
        }else{
            p.setShader(new LinearGradient(lx,ly,rx,ry,colors,new float[]{0,.25f,.72f,1},Shader.TileMode.CLAMP));p.setAlpha(opacity);c.drawRect(r,p);
        }
        p.setShader(new LinearGradient(lx,ly,rx,ry,new int[]{0x90ffffff,0x25ffffff,0x00ffffff,0x00ffffff},new float[]{0,band*.5f,band,1},Shader.TileMode.CLAMP));p.setAlpha(Math.round(opacity*highlight));c.drawRect(r,p);
        p.setShader(new RadialGradient(r.centerX()-(float)direction[0]*r.width()*.3f,r.centerY()-(float)direction[1]*r.height()*.3f,Math.max(1,Math.max(r.width(),r.height())*(.35f+band)),new int[]{0x55d3eaff,0x00d3eaff},null,Shader.TileMode.CLAMP));p.setAlpha(Math.round(opacity*strength));c.drawRect(r,p);
        p.setShader(new LinearGradient(lx,ly,rx,ry,new int[]{0xffd9e8ef,0xff586673,0xff14191f,0xff82939e},new float[]{0,.15f,.60f,1},Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,bevel*2));p.setAlpha(Math.round(opacity*strength*edge));if(bevel>0)c.drawPath(path,p);
        if(!material.equals("glass")&&shape.optInt("microGrain",0)>0){
            double grain=V11ShapeGeometry.bound(shape.optDouble("microGrain",0),0,0,100)/100;
            float period=V11BackdropMath.grainPeriod(Math.min(r.width(),r.height()),grain);
            p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(r.left,r.top,r.left+(float)direction[0]*period,r.top+(float)direction[1]*period,new int[]{0x18ffffff,0x00000000,0x18000000,0x00000000,0x18ffffff},null,Shader.TileMode.REPEAT));p.setAlpha(Math.round(opacity*(float)grain*.5f));c.drawRect(r,p);
        }
        c.restore();return true;
    }
    private NativeV11Materials(){}
}
