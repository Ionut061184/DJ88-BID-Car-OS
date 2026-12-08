package ro.dj88bid.car;

/** Contract corresponding to V11 mediaSnapshot fields, without mock playback. */
public final class V11MediaSnapshot {
    public final boolean access,available,playing,seekable;
    public final String title,artist;
    public final long position,duration;
    public V11MediaSnapshot(boolean access,boolean available,boolean playing,boolean seekable,String title,String artist,long position,long duration){
        this.access=access;this.available=access&&available;this.playing=this.available&&playing;
        this.duration=this.available&&duration>0?duration:-1;
        this.position=this.available&&position>=0?(this.duration>0?Math.min(position,this.duration):position):-1;
        this.seekable=this.available&&seekable&&this.duration>0;
        this.title=this.available&&title!=null?title:"";this.artist=this.available&&artist!=null?artist:"";
    }
    public static V11MediaSnapshot unavailable(boolean access){return new V11MediaSnapshot(access,false,false,false,"","",-1,-1);}
    public double progress(){return available&&duration>0&&position>=0?(double)position/duration:Double.NaN;}
    public long seekPosition(double fraction){return seekable&&Double.isFinite(fraction)?Math.round(Math.max(0,Math.min(1,fraction))*duration):-1;}
}
