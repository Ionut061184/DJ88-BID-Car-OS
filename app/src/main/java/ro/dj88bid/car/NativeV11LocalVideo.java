package ro.dj88bid.car;
import android.content.Context;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.*;
import android.widget.*;

/** Local media rendered through TextureView, so container alpha composes with the editor. */
final class NativeV11LocalVideo extends FrameLayout {
    private final TextureView video;
    private final TextView message;
    private final Uri uri;
    private MediaPlayer player;
    private Surface surface;
    private boolean prepared,closed;
    NativeV11LocalVideo(Context context,Uri uri,Runnable close){
        super(context);this.uri=uri;setBackgroundColor(Color.BLACK);setClickable(true);
        video=new TextureView(context);video.setOpaque(false);
        addView(video,new LayoutParams(-1,-1,Gravity.CENTER));
        message=new TextView(context);message.setTextColor(Color.WHITE);message.setText("Se deschide video…");message.setGravity(Gravity.CENTER);
        addView(message,new LayoutParams(-1,-1,Gravity.CENTER));
        LinearLayout bar=new LinearLayout(context);bar.setGravity(Gravity.END);bar.setBackgroundColor(0x88000000);
        Button play=new Button(context);play.setText("▶ / Ⅱ");play.setContentDescription("Redare / pauză");
        play.setOnClickListener(v->{MediaPlayer p=player;if(prepared&&!closed&&p!=null)try{if(p.isPlaying())p.pause();else{message.setVisibility(GONE);p.start();}}catch(IllegalStateException e){fail("Redare indisponibilă");}});
        Button stop=new Button(context);stop.setText("✕");stop.setContentDescription("Închide video");stop.setOnClickListener(v->close.run());
        bar.addView(play);bar.addView(stop);addView(bar,new LayoutParams(-1,-2,Gravity.TOP));
        video.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
            @Override public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){open(t);}
            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){fit();}
            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture t){disposePlayer();return true;}
            @Override public void onSurfaceTextureUpdated(SurfaceTexture t){}
        });
    }
    private void open(SurfaceTexture t){
        if(closed)return;disposePlayer();message.setText("Se deschide video…");message.setVisibility(VISIBLE);
        try{
            surface=new Surface(t);MediaPlayer p=new MediaPlayer();player=p;
            p.setDataSource(getContext(),uri);p.setSurface(surface);
            p.setOnPreparedListener(mp->{if(closed||mp!=player)return;prepared=true;fit();message.setVisibility(GONE);});
            p.setOnVideoSizeChangedListener((mp,w,h)->{if(mp==player)fit();});
            p.setOnCompletionListener(mp->{if(!closed&&mp==player){message.setText("Redare terminată");message.setVisibility(VISIBLE);}});
            p.setOnErrorListener((mp,what,extra)->{if(mp==player)fail("Format sau sursă video indisponibilă");return true;});
            p.prepareAsync();
        }catch(Exception e){fail("Format sau sursă video indisponibilă");}
    }
    private void fit(){
        MediaPlayer p=player;if(!prepared||p==null)return;
        int vw=p.getVideoWidth(),vh=p.getVideoHeight(),w=video.getWidth(),h=video.getHeight();if(vw<=0||vh<=0||w<=0||h<=0)return;
        float s=Math.min(w/(float)vw,h/(float)vh);
        android.graphics.Matrix m=new android.graphics.Matrix();m.setScale(vw*s/w,vh*s/h,w/2f,h/2f);video.setTransform(m);
    }
    private void fail(String text){disposePlayer();message.setText(text);message.setVisibility(VISIBLE);}
    private void disposePlayer(){
        prepared=false;MediaPlayer p=player;player=null;
        if(p!=null)try{p.release();}catch(RuntimeException ignored){}
        if(surface!=null){surface.release();surface=null;}
    }
    void release(){closed=true;disposePlayer();}
}
