package ro.dj88bid.car;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.View;
import java.util.*;

/** Plays only the three preserved V11 WebP assets, with a static fallback on older Android. */
final class NativeV11Animations {
    private final Context context;
    private final View host;
    private final Map<String,Drawable> assets=new HashMap<>();
    private final Set<String> failed=new HashSet<>(), visible=new HashSet<>();
    private boolean running;
    NativeV11Animations(Context c,View view){context=c;host=view;}
    private static boolean allowed(String name){return "livefrog".equals(name)||"livesnow".equals(name)||"designfrog_anim".equals(name);}
    void beginFrame(){visible.clear();}
    void endFrame(){if(Build.VERSION.SDK_INT>=28)for(Map.Entry<String,Drawable> e:assets.entrySet())if(!visible.contains(e.getKey()))((AnimatedImageDrawable)e.getValue()).stop();}
    void active(boolean yes){running=yes;if(!yes&&Build.VERSION.SDK_INT>=28)for(Drawable d:assets.values())((AnimatedImageDrawable)d).stop();}
    boolean owns(Drawable d){return assets.containsValue(d);}
    boolean draw(Canvas c,RectF r,String name,String mode){
        if(Build.VERSION.SDK_INT<28||!allowed(name)||failed.contains(name))return false;
        try{
            Drawable drawable=assets.get(name);
            if(drawable==null){
                drawable=ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.getAssets(),"v11_native/original/CLP11/"+name+".webp"));
                if(!(drawable instanceof AnimatedImageDrawable)){failed.add(name);return false;}
                assets.put(name,drawable);drawable.setCallback(host);
                ((AnimatedImageDrawable)drawable).setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
            }
            visible.add(name);RectF dst=NativeV11Images.fit(r,drawable.getIntrinsicWidth(),drawable.getIntrinsicHeight(),mode);
            int l=Math.round(dst.left),t=Math.round(dst.top),right=Math.round(dst.right),bottom=Math.round(dst.bottom);
            Rect old=drawable.getBounds();if(old.left!=l||old.top!=t||old.right!=right||old.bottom!=bottom)drawable.setBounds(l,t,right,bottom);
            AnimatedImageDrawable anim=(AnimatedImageDrawable)drawable;
            if(running&&!anim.isRunning())anim.start();
            c.save();c.clipRect(r);drawable.draw(c);c.restore();return true;
        }catch(Exception|OutOfMemoryError ex){failed.add(name);Drawable old=assets.remove(name);if(old instanceof AnimatedImageDrawable)((AnimatedImageDrawable)old).stop();return false;}
    }
}
