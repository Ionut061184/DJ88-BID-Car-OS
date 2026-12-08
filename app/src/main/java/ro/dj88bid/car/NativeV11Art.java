package ro.dj88bid.car;
import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class NativeV11Art {
    private final Context context;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final NativeV11TextureCache cache;
    private JSONObject originals;
    NativeV11Art(Context context,NativeV11TextureCache cache){this.context=context;this.cache=cache;}
    private JSONObject originalIndex(){if(originals!=null)return originals;try(InputStream in=context.getAssets().open("v11_native/original-assets.json")){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);originals=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}catch(Exception e){originals=new JSONObject();}return originals;}
    Bitmap facade(){return cache.asset(context,"facade.webp");}
    Bitmap original(String key,boolean thumb){return cache.asset(context,originalIndex().optString(key,""));}
    JSONObject readModels() throws Exception {
        try(InputStream in=context.getAssets().open("v11_native/diamond.json")){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
        }
    }
    private Bitmap load(String key,String layer,boolean thumb){
        if(!key.matches("[a-z0-9_]+"))return null;
        return cache.asset(context,"diamond/"+key+"_"+layer+".png");
    }
    void draw(Canvas canvas,RectF rect,String key,int glass,int rim,boolean thumb){
        Bitmap g=load(key,"glass",thumb),r=load(key,"rim",thumb);
        Bitmap source=r!=null?r:g;if(source==null)return;
        float scale=Math.min(rect.width()/source.getWidth(),rect.height()/source.getHeight());
        float w=source.getWidth()*scale,h=source.getHeight()*scale;
        RectF fit=new RectF(rect.centerX()-w/2,rect.centerY()-h/2,rect.centerX()+w/2,rect.centerY()+h/2);
        if(g!=null){paint.setAlpha(Math.round(Math.max(0,Math.min(100,glass))*2.55f));canvas.drawBitmap(g,null,fit,paint);}
        if(r!=null){paint.setAlpha(Math.round(Math.max(0,Math.min(100,rim))*2.55f));canvas.drawBitmap(r,null,fit,paint);}
        paint.setAlpha(255);
    }
}
