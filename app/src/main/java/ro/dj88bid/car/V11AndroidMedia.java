package ro.dj88bid.car;
import android.content.*;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.SystemClock;
import java.util.List;
/** Foreground polling adapter. No fake player state and no notification logging. */
public final class V11AndroidMedia {
    private final Context context;
    private final MediaSessionManager manager;
    private final ComponentName listener;
    private String chosenPackage="";
    public V11AndroidMedia(Context ctx){context=ctx;manager=(MediaSessionManager)ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);listener=new ComponentName(ctx,V11MediaAccessService.class);}
    public void choosePackage(String packageName){chosenPackage=packageName==null?"":packageName;}
    private List<MediaController> sessions(){if(manager==null)return java.util.Collections.emptyList();return manager.getActiveSessions(listener);}
    private MediaController choose(List<MediaController> all){
        if(!chosenPackage.isEmpty()){for(MediaController c:all)if(chosenPackage.equals(c.getPackageName()))return c;return null;}
        for(MediaController c:all){PlaybackState s=c.getPlaybackState();if(s!=null&&s.getState()==PlaybackState.STATE_PLAYING)return c;}
        return all.isEmpty()?null:all.get(0);
    }
    private V11MediaSnapshot read(MediaController c){
        if(c==null)return V11MediaSnapshot.unavailable(true);
        PlaybackState s=c.getPlaybackState();MediaMetadata m=c.getMetadata();
        if(s==null)return V11MediaSnapshot.unavailable(true);
        long duration=m==null?-1:m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        boolean playing=s.getState()==PlaybackState.STATE_PLAYING;
        return new V11MediaSnapshot(true,true,playing,(s.getActions()&PlaybackState.ACTION_SEEK_TO)!=0,m==null?null:m.getString(MediaMetadata.METADATA_KEY_TITLE),m==null?null:m.getString(MediaMetadata.METADATA_KEY_ARTIST),V11MediaControls.extrapolate(s.getPosition(),duration,s.getLastPositionUpdateTime(),SystemClock.elapsedRealtime(),s.getPlaybackSpeed(),playing),duration);
    }
    public List<String> playerPackages(){try{java.util.LinkedHashSet<String> ids=new java.util.LinkedHashSet<>();for(MediaController c:sessions())ids.add(c.getPackageName());return new java.util.ArrayList<>(ids);}catch(RuntimeException ex){return java.util.Collections.emptyList();}}
    public String activePackage(){try{MediaController c=choose(sessions());return c==null?"":c.getPackageName();}catch(RuntimeException ex){return "";}}
    public android.graphics.Bitmap cover(){try{MediaController c=choose(sessions());MediaMetadata data=c==null?null:c.getMetadata();if(data==null)return null;android.graphics.Bitmap b=data.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);if(b==null)b=data.getBitmap(MediaMetadata.METADATA_KEY_ART);if(b==null)return null;int max=Math.max(b.getWidth(),b.getHeight());return max>512?android.graphics.Bitmap.createScaledBitmap(b,Math.max(1,b.getWidth()*512/max),Math.max(1,b.getHeight()*512/max),true):b;}catch(RuntimeException ex){return null;}}
    public V11MediaSnapshot snapshot(){try{return read(choose(sessions()));}catch(SecurityException ex){return V11MediaSnapshot.unavailable(false);}catch(RuntimeException ex){return V11MediaSnapshot.unavailable(true);}}
    public boolean command(String id,double fraction){
        try{MediaController c=choose(sessions());if(c==null)return false;PlaybackState state=c.getPlaybackState();if(state==null)return false;
            V11MediaSnapshot s=read(c);MediaController.TransportControls t=c.getTransportControls();
            switch(V11MediaControls.decide(s,state.getActions(),id)){
                case PLAY:t.play();return true;case PAUSE:t.pause();return true;
                case TOGGLE:return c.dispatchMediaButtonEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))&&c.dispatchMediaButtonEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                case PREVIOUS:t.skipToPrevious();return true;case NEXT:t.skipToNext();return true;
                case SEEK:long pos=s.seekPosition(fraction);if(pos<0)return false;t.seekTo(pos);return true;
                default:return false;
            }
        }catch(RuntimeException ex){return false;}
    }
    public boolean volume(String id){try{AudioManager a=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);if(a==null)return false;int direction="p_vol_min".equals(id)?AudioManager.ADJUST_LOWER:"p_vol_max".equals(id)?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_SAME;if(direction==AudioManager.ADJUST_SAME)return false;a.adjustStreamVolume(AudioManager.STREAM_MUSIC,direction,0);return true;}catch(RuntimeException ex){return false;}}
}
