package ro.dj88bid.car;

/** Full viewport geometry, matching the approved V11 HTML stage and percentage hit targets. */
public final class V11AdaptiveLayout {
    public static final int DESIGN_W=1280, DESIGN_H=720;
    public static final class Box {
        public final int x,y,w,h;
        Box(int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;}
    }
    public static Box workspace(int w,int h){
        if(w<=0||h<=0)return new Box(0,0,0,0);
        return new Box(0,0,w,h);
    }
    private static final float[] HOT_X={.720f,.773f,.826f,.883f,.937f};
    private static final float[] HOT_W={.051f,.051f,.051f,.050f,.047f};
    public static Box toolbarTarget(Box board,int i){
        int left=board.x+Math.round(board.w*HOT_X[i]);
        int right=board.x+Math.round(board.w*(HOT_X[i]+HOT_W[i]));
        return new Box(left,board.y+Math.round(board.h*.02f),Math.max(1,right-left),Math.max(1,Math.round(board.h*.11f)));
    }
    public static Box tray(int w,int h,Box board){
        if(w<=0||h<=0)return new Box(0,0,0,0);
        int th=Math.max(1,Math.min(h,(int)Math.round(board.h*.19)));
        if(h>w){th=Math.max(th,(int)Math.round(h*.16));return new Box(Math.round(w*.02f),Math.max(0,h-th-Math.round(h*.02f)),Math.max(1,Math.round(w*.96f)),th);}
        return new Box(board.x+Math.round(board.w*.27f),board.y+Math.round(board.h*.79f),Math.max(1,Math.round(board.w*.70f)),th);
    }
    public static Box panel(int w,int h,Box board,String edge,int preferredMinWidth,int toolbarHeight){
        if(w<=0||h<=0)return new Box(0,0,0,0);
        int margin=Math.max(0,Math.round(Math.min(w,h)*.02f));
        if(h>w){
            int availableTop=board.y-toolbarHeight-2*margin;
            if((edge.equals("left")||edge.equals("right")||edge.equals("top"))&&availableTop>=Math.round(h*.17f))return new Box(margin,toolbarHeight+margin,Math.max(1,w-2*margin),availableTop);
            if(edge.equals("bottom")){int ph=Math.max(1,Math.round(h*.18f));return new Box(margin,h-ph-margin,Math.max(1,w-2*margin),ph);}
            int ph=Math.max(1,Math.min(h-toolbarHeight-margin,Math.round(h*.44f)));
            return new Box(margin,Math.min(Math.max(0,h-ph),toolbarHeight+margin),Math.max(1,w-2*margin),ph);
        }
        int pw=Math.min(Math.max(1,w-2*margin),Math.max(Math.round(board.w*.25f),Math.min(preferredMinWidth,Math.round(w*.44f))));
        int ph=Math.max(1,Math.round(board.h*.65f)),x=board.x+Math.round(board.w*.016f),y=board.y+Math.round(board.h*.15f);
        if(edge.equals("right"))x=board.x+board.w-pw-Math.round(board.w*.016f);
        if(edge.equals("top")){pw=Math.min(Math.max(1,w/2),Math.max(preferredMinWidth,Math.round(board.w*.235f)));ph=Math.max(1,Math.round(board.h*.80f));x=board.x+board.w-pw-Math.round(board.w*.02f);y=board.y+Math.round(board.h*.14f);}
        if(edge.equals("bottom")){pw=Math.max(1,Math.round(board.w*.46f));ph=Math.max(1,Math.round(board.h*.18f));x=board.x+Math.round(board.w*.27f);y=board.y+board.h-ph-Math.round(board.h*.02f);}
        return new Box(Math.max(0,Math.min(w-pw,x)),Math.max(0,Math.min(h-ph,y)),pw,ph);
    }
    private V11AdaptiveLayout(){}
}
