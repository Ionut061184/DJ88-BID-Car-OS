package ro.dj88bid.car;
public final class V11AdaptiveLayoutTest {
    static int checks;
    static void check(boolean b,String label){if(!b)throw new AssertionError(label);checks++;}
    static boolean inside(V11AdaptiveLayout.Box b,int w,int h){return b.x>=0&&b.y>=0&&b.w>0&&b.h>0&&b.x+b.w<=w&&b.y+b.h<=h;}
    public static void main(String[] args){
        int[][] sizes={{1280,720},{1920,1080},{2560,1440},{1024,600},{800,480},{480,800},{720,1280},{1080,2400},{1920,720},{3440,1440},{800,800},{360,640}};
        for(int[] s:sizes){int w=s[0],h=s[1];V11AdaptiveLayout.Box b=V11AdaptiveLayout.workspace(w,h);
            check(inside(b,w,h),"workspace bounds "+w+"x"+h);
            check(b.x==0&&b.y==0&&b.w==w&&b.h==h,"full viewport "+w+"x"+h);
            int end=0;
            for(int j=0;j<5;j++){V11AdaptiveLayout.Box hot=V11AdaptiveLayout.toolbarTarget(b,j);
                check(inside(hot,w,h),"hot target bounds");
                check(hot.x>=end&&hot.x>=Math.round(w*.72f),"hot target non-overlap and emblem clear");
                end=hot.x+hot.w;
            }
            check(inside(V11AdaptiveLayout.tray(w,h,b),w,h),"tray bounds");
            for(String edge:new String[]{"left","right","top","bottom"})check(inside(V11AdaptiveLayout.panel(w,h,b,edge,240,48),w,h),"panel "+edge);
        }
        V11AdaptiveLayout.Box q=V11AdaptiveLayout.workspace(1280,720);check(q.x==0&&q.y==0&&q.w==1280&&q.h==720,"QF001 full native canvas");
        V11AdaptiveLayout.Box t=V11AdaptiveLayout.tray(1280,720,q);check(t.x==346&&t.y==569&&t.w==896&&t.h==137,"QF001 original tray geometry");
        check(V11AdaptiveLayout.workspace(0,0).w==0,"unmeasured view");
        System.out.println("TOTAL "+checks+" PASS");
    }
}
