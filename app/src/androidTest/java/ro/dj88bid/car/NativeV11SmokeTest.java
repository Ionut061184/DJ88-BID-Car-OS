package ro.dj88bid.car;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class NativeV11SmokeTest {
    private static NativeV11Canvas scene(View v){
        if(v instanceof NativeV11Canvas)return (NativeV11Canvas)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){NativeV11Canvas s=scene(g.getChildAt(i));if(s!=null)return s;}}
        return null;
    }
    private static boolean containsText(View v,String expected){
        if(v instanceof TextView&&((TextView)v).getText().toString().contains(expected))return true;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(containsText(g.getChildAt(i),expected))return true;}
        return false;
    }
    private static JSONArray boxes(NativeV11Canvas s)throws Exception{
        JSONObject root=new JSONObject(s.exportTheme());
        return root.getJSONArray("pages").getJSONObject(root.getInt("page")).getJSONArray("boxes");
    }
    private static JSONObject box(NativeV11Canvas s)throws Exception{return boxes(s).getJSONObject(0);}
    private static void touch(NativeV11Canvas s,float x,float y,float endX,float endY){
        long t=SystemClock.uptimeMillis();
        MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x,y,0);
        MotionEvent move=MotionEvent.obtain(t,t+40,MotionEvent.ACTION_MOVE,endX,endY,0);
        MotionEvent up=MotionEvent.obtain(t,t+80,MotionEvent.ACTION_UP,endX,endY,0);
        try{s.dispatchTouchEvent(down);if(x!=endX||y!=endY)s.dispatchTouchEvent(move);s.dispatchTouchEvent(up);}finally{down.recycle();move.recycle();up.recycle();}
    }
    private static void capture(Activity a,String filename)throws Exception{
        View root=a.getWindow().getDecorView();
        Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
        try{root.draw(new Canvas(b));try(FileOutputStream out=new FileOutputStream(new File(a.getFilesDir(),filename))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}}finally{b.recycle();}
    }
    @Test public void actualAndroidEditorStateGesturesAndRendering()throws Exception{
        Instrumentation inst=InstrumentationRegistry.getInstrumentation();
        Intent intent=new Intent(inst.getTargetContext(),NativeV11Activity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity=inst.startActivitySync(intent);
        try{
            inst.waitForIdleSync();
            AtomicReference<Throwable> error=new AtomicReference<>();
            inst.runOnMainSync(()->{
                try{
                    View root=activity.getWindow().getDecorView();
                    NativeV11Canvas s=scene(root);assertNotNull("Native editor view",s);
                    assertTrue(s.getWidth()>0&&s.getHeight()>0);
                    s.reset();assertEquals(0,boxes(s).length());capture(activity,"v11-clean.png");
                    s.add("o_favorite",0);assertTrue(s.hasSelection());assertEquals(1,boxes(s).length());
                    assertTrue(s.addFavorite("com.android.settings/com.android.settings.Settings","Settings"));
                    assertTrue(s.addFavorite("test.example/test.example.Sample","Example"));
                    s.setFavoriteSetting("cols",2);s.setFavoriteSetting("rows",2);s.toggleFavoriteInfinite();
                    assertTrue(s.addFavoriteFolder("Demo"));s.toggleFavoriteFolder(0,"Demo");assertTrue(s.inFavoriteFolder(0,"Demo"));
                    s.renameFavorite(0,"Setări");s.chooseIconSample(0,0);s.setIconGeometry(0,10,10,80,80);
                    assertEquals(2,s.favoriteApps().length());assertEquals("Setări",s.favoriteApps().getJSONObject(0).getString("actionLabel"));
                    s.setBoxNumber("opacity",.4);assertEquals(.4,box(s).getDouble("opacity"),.001);
                    s.undo();assertEquals(1,box(s).optDouble("opacity",1),.001);
                    s.redo();assertEquals(.4,box(s).getDouble("opacity"),.001);
                    float cx=s.getWidth()*.475f,cy=s.getHeight()*.475f;
                    touch(s,cx,cy,cx+s.getWidth()*.05f,cy);
                    assertEquals(40,box(s).getDouble("x"),.6);
                    assertTrue(s.hasSelection());s.setBoxNumber("opacity",1);
                    s.setBoxNumber("w",30);s.setBoxNumber("h",30);
                    capture(activity,"v11-container-selected.png");
                    Field f=NativeV11Canvas.class.getDeclaredField("contextButtons");f.setAccessible(true);
                    RectF[] controls=(RectF[])f.get(s);RectF settings=controls[0];
                    assertFalse(settings.isEmpty());touch(s,settings.centerX(),settings.centerY(),settings.centerX(),settings.centerY());
                    assertTrue("Context control opens layers",containsText(root,"Layers widget"));capture(activity,"v11-context-layers.png");
                    touch(s,3,s.getHeight()*.85f,3,s.getHeight()*.85f);assertFalse(s.hasSelection());
                    assertTrue(s.save());String saved=s.exportTheme();s.reset();s.loadSaved();assertEquals(saved,s.exportTheme());
                    assertTrue(NativeV11Canvas.valid(new JSONObject(saved)));
                    capture(activity,"v11-saved-restored.png");
                    s.reset();assertTrue(s.save());
                }catch(Throwable t){error.set(t);}
            });
            if(error.get()!=null)throw new AssertionError("Native Android regression",error.get());
        }finally{inst.runOnMainSync(activity::finish);}
    }
}
