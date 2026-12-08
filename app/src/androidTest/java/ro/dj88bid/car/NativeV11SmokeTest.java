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
                    // Reproduce the reported Play widget at 100%: all four directions must work.
                    s.add("p_play",0);
                    capture(activity,"v11-play-before.png");
                    Field arrowsField=NativeV11Canvas.class.getDeclaredField("fineButtons");arrowsField.setAccessible(true);
                    RectF[] arrows=(RectF[])arrowsField.get(s);
                    double bw0=box(s).getDouble("w"),bh0=box(s).getDouble("h");
                    for(int i:new int[]{4,0,5,1}){
                        RectF arrow=arrows[i];assertFalse("Fine arrow exists",arrow.isEmpty());
                        double x=s.layerNumber("x",0),y=s.layerNumber("y",0);
                        touch(s,arrow.centerX(),arrow.centerY(),arrow.centerX(),arrow.centerY());
                        double dx=(s.layerNumber("x",0)-x)*s.getWidth()*bw0/10000,dy=(s.layerNumber("y",0)-y)*s.getHeight()*bh0/10000;
                        assertEquals(i==4?1:i==5?-1:0,dx,.05);assertEquals(i==0?-1:i==1?1:0,dy,.05);
                        assertEquals(100,s.layerNumber("w",0),.001);assertEquals(100,s.layerNumber("h",0),.001);
                        assertEquals(bw0,box(s).getDouble("w"),.001);assertEquals(bh0,box(s).getDouble("h"),.001);
                    }
                    RectF arrow=arrows[4];for(int n=0;n<20;n++)touch(s,arrow.centerX(),arrow.centerY(),arrow.centerX(),arrow.centerY());
                    JSONObject layer=box(s).getJSONArray("groups").getJSONObject(0).getJSONArray("layers").getJSONObject(0);
                    RectF outer=new RectF(0,0,(float)(bw0*s.getWidth()/100),(float)(bh0*s.getHeight()/100));
                    RectF fitted=s.layerRect(outer,layer);
                    assertEquals(outer.width()-20,fitted.width(),.05);
                    assertEquals(outer.right,fitted.right,.05);
                    assertEquals(outer.height(),fitted.height(),.05);
                    capture(activity,"v11-play-after.png");
                    s.setLayerNumber("x",0);s.setLayerNumber("y",0);
                    layer=box(s).getJSONArray("groups").getJSONObject(0).getJSONArray("layers").getJSONObject(0);
                    assertEquals(outer.width(),s.layerRect(outer,layer).width(),.05);
                    s.setLayerNumber("y",-10);
                    layer=box(s).getJSONArray("groups").getJSONObject(0).getJSONArray("layers").getJSONObject(0);
                    assertEquals(outer.height()*.9,s.layerRect(outer,layer).height(),.05);
                    assertEquals(0,s.layerRect(outer,layer).top,.05);
                    s.reset();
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
                    // Fine controls move a layer by one physical pixel, never resize its container.
                    s.setLayerNumber("w",60);s.setLayerNumber("h",60);s.setLayerNumber("x",20);s.setLayerNumber("y",20);
                    double containerX=box(s).getDouble("x"),containerW=box(s).getDouble("w"),layerX=s.layerNumber("x",0);
                    capture(activity,"v11-container-selected.png");
                    Field fineField=NativeV11Canvas.class.getDeclaredField("fineButtons");fineField.setAccessible(true);
                    RectF[] fine=(RectF[])fineField.get(s);
                    int safe=Math.round(44*activity.getResources().getDisplayMetrics().density);
                    for(int i=0;i<8;i++){assertFalse("All eight arrows available at 1280x720",fine[i].isEmpty());assertTrue(fine[i].left>=safe&&fine[i].right<=s.getWidth()-safe);for(int j=0;j<i;j++)assertFalse(RectF.intersects(fine[i],fine[j]));}
                    touch(s,fine[4].centerX(),fine[4].centerY(),fine[4].centerX(),fine[4].centerY());
                    assertEquals(1,(s.layerNumber("x",0)-layerX)*s.getWidth()*containerW/10000,.05);
                    assertEquals(containerX,box(s).getDouble("x"),.001);assertEquals(containerW,box(s).getDouble("w"),.001);
                    assertEquals(60,s.layerNumber("w",0),.001);
                    s.toggleContentEditing();assertTrue(s.editingContent());
                    float bx=(float)(box(s).getDouble("x")*s.getWidth()/100),by=(float)(box(s).getDouble("y")*s.getHeight()/100),bw=(float)(containerW*s.getWidth()/100),bh=(float)(box(s).getDouble("h")*s.getHeight()/100);
                    float right=bx+bw*(float)(s.layerNumber("x",0)+s.layerNumber("w",0))/100,midY=by+bh*.5f;
                    touch(s,right,midY,right+bw*.1f,midY);
                    assertEquals(70,s.layerNumber("w",0),.6);assertEquals(60,s.layerNumber("h",0),.001);assertEquals(containerW,box(s).getDouble("w"),.001);
                    s.toggleContentEditing();
                    capture(activity,"v11-content-resized.png");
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
