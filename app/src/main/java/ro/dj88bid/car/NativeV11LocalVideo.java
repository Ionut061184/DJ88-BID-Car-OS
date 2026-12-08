package ro.dj88bid.car;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.view.*;
import android.widget.*;

/** Native local-media overlay. Never hosts an external Activity. */
final class NativeV11LocalVideo extends FrameLayout {
    private final VideoView video;
    private final TextView message;
    private boolean prepared,closed;
    NativeV11LocalVideo(Context context,Uri uri,Runnable close){
        super(context);setBackgroundColor(Color.BLACK);setClickable(true);
        video=new VideoView(context);
        addView(video,new LayoutParams(-1,-1,Gravity.CENTER));
        message=new TextView(context);message.setTextColor(Color.WHITE);message.setText("Se deschide video…");message.setGravity(Gravity.CENTER);
        addView(message,new LayoutParams(-1,-1,Gravity.CENTER));
        LinearLayout bar=new LinearLayout(context);bar.setGravity(Gravity.END);bar.setBackgroundColor(0x88000000);
        Button play=new Button(context);play.setText("▶ / Ⅱ");play.setContentDescription("Redare / pauză");
        play.setOnClickListener(v->{if(prepared&&!closed){if(video.isPlaying())video.pause();else video.start();}});
        Button stop=new Button(context);stop.setText("✕");stop.setContentDescription("Închide video");stop.setOnClickListener(v->close.run());
        bar.addView(play);bar.addView(stop);addView(bar,new LayoutParams(-1,-2,Gravity.TOP));
        video.setOnPreparedListener(mp->{if(closed)return;prepared=true;message.setVisibility(GONE);/* Explicit play, no autoplay. */});
        video.setOnCompletionListener(mp->{message.setText("Redare terminată");message.setVisibility(VISIBLE);});
        video.setOnErrorListener((mp,what,extra)->{prepared=false;message.setText("Format sau sursă video indisponibilă");message.setVisibility(VISIBLE);return true;});
        video.setVideoURI(uri);
    }
    void release(){closed=true;prepared=false;try{video.stopPlayback();}catch(RuntimeException ignored){}}
}
