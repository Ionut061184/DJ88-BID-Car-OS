package ro.dj88bid.car;
/** Pure command policy. Android adapter must recheck the selected live session. */
public final class V11MediaControls {
    public static final long STOP=1, PAUSE=2, PLAY=4, PREVIOUS=16, NEXT=32, SEEK=256, TOGGLE=512;
    public enum Command { NONE, PLAY, PAUSE, TOGGLE, PREVIOUS, NEXT, SEEK }
    public static Command decide(V11MediaSnapshot s,long actions,String id){
        if(s==null||!s.available||id==null)return Command.NONE;
        switch(id){
            case "p_prew":return (actions&PREVIOUS)!=0?Command.PREVIOUS:Command.NONE;
            case "p_next":return (actions&NEXT)!=0?Command.NEXT:Command.NONE;
            case "p_play":
                if(s.playing&&(actions&PAUSE)!=0)return Command.PAUSE;
                if(!s.playing&&(actions&PLAY)!=0)return Command.PLAY;
                return (actions&TOGGLE)!=0?Command.TOGGLE:Command.NONE;
            case "p_progress":return s.seekable&&(actions&SEEK)!=0?Command.SEEK:Command.NONE;
            default:return Command.NONE;
        }
    }
    public static long extrapolate(long position,long duration,long updated,long now,float speed,boolean playing){
        if(position<0)return -1;
        double p=position;
        if(playing&&updated>0&&now>=updated&&Float.isFinite(speed))p+=(now-updated)*(double)speed;
        p=Math.max(0,p);if(duration>0)p=Math.min(duration,p);
        return Math.round(p);
    }
    private V11MediaControls(){}
}
