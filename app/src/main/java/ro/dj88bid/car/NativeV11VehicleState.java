package ro.dj88bid.car;

/** Read-only, normalized state for visual layers. No CAN IDs, vendor protocol
 * or vehicle commands are assumed. Bit indices are internal, never raw CAN bits. */
final class NativeV11VehicleState {
    static final String[] PARTS={"door_fl","door_fr","door_rl","door_rr","hood","tailgate"};
    static final int ALL=(1<<PARTS.length)-1;
    private static final long TTL_MS=5000;
    private final long[] seen=new long[PARTS.length];
    private int known,opened;
    static String key(int part,int state){return "vehicle_"+PARTS[part]+"_"+(state==1?"open":state==0?"closed":"unknown");}
    static boolean isEvent(String event){if(event==null)return false;for(int p=0;p<PARTS.length;p++)for(int s=-1;s<=1;s++)if(key(p,s).equals(event))return true;return false;}
    synchronized void clear(){known=opened=0;}
    /** Adapter must supply verified normalized observations and monotonic receive time.
     * Unreported channels do not become closed. Delayed observations cannot replace newer ones. */
    synchronized void observe(int validMask,int openMask,long now){
        if(now<0||(validMask&~ALL)!=0||(openMask&~validMask)!=0)throw new IllegalArgumentException("Invalid normalized observation");
        for(int p=0;p<PARTS.length;p++){
            int b=1<<p;if((validMask&b)==0)continue;
            if((known&b)!=0&&now<seen[p])continue;
            known|=b;opened=(opened&~b)|(openMask&b);seen[p]=now;
        }
    }
    synchronized int get(int part,long now){
        if(part<0||part>=PARTS.length)throw new IllegalArgumentException("Invalid part");
        int b=1<<part;
        if((known&b)==0||now<seen[part]||now-seen[part]>TTL_MS)return -1;
        return (opened&b)!=0?1:0;
    }
    synchronized boolean matches(String event,long now){
        if(event==null)return false;
        for(int p=0;p<PARTS.length;p++)if(key(p,get(p,now)).equals(event))return true;
        return false;
    }
}
