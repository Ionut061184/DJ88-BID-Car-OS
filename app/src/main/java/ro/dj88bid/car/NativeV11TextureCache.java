package ro.dj88bid.car;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import java.io.*;

/** Shared by one editor instance. No downsampling, recycling live bitmaps or rewriting assets. */
final class NativeV11TextureCache {
    private final LruCache<String,Bitmap> images=new LruCache<String,Bitmap>(V11RenderPolicy.cacheBudget(Runtime.getRuntime().maxMemory())){
        @Override protected int sizeOf(String key,Bitmap image){return image.getAllocationByteCount();}
    };
    Bitmap asset(Context ctx,String path){
        if(path.isEmpty()||path.endsWith(".svg"))return null;
        String key="asset:"+path;Bitmap b=images.get(key);if(b!=null)return b;
        try(InputStream in=ctx.getAssets().open("v11_native/"+path)){
            return retain(key,BitmapFactory.decodeStream(in,null,options()));
        }catch(IOException|RuntimeException ex){return null;}catch(OutOfMemoryError ex){images.evictAll();return null;}
    }
    Bitmap imported(File file,String hash){
        String key="import:"+hash;Bitmap b=images.get(key);if(b!=null)return b;
        try{return retain(key,BitmapFactory.decodeFile(file.getPath(),options()));}
        catch(RuntimeException ex){return null;}catch(OutOfMemoryError ex){images.evictAll();return null;}
    }
    private Bitmap retain(String key,Bitmap b){if(b!=null&&b.getAllocationByteCount()<=images.maxSize())images.put(key,b);return b;}
    private static BitmapFactory.Options options(){
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=1;opt.inScaled=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;return opt;
    }
    void trim(int level){
        if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)images.evictAll();
        else if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)images.trimToSize(images.maxSize()/2);
    }
    void clear(){images.evictAll();}
}
