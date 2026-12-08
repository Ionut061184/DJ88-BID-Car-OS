package ro.dj88bid.car;
public final class V11ContentPositionTest {
    private static int checks;
    private static void eq(double a,double b){checks++;if(Math.abs(a-b)>.000001)throw new AssertionError(a+" != "+b);}
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("Invalid content geometry");}
    public static void main(String[] args){
        for(int pixels:new int[]{50,128,320,720,1280,1920}){
            for(double size:new double[]{3,30,60,99,100}){
                double initial=(100-size)/2;
                double right=V11ContentPosition.nudge(initial,size,1,pixels);
                double left=V11ContentPosition.nudge(initial,size,-1,pixels);
                eq((right-initial)*pixels/100,1);
                eq((left-initial)*pixels/100,-1);
                ok(V11ContentPosition.valid(right,size));ok(V11ContentPosition.valid(left,size));
                eq(V11ContentPosition.nudge(right,size,-1,pixels),initial);
                double hi=V11ContentPosition.clamp(1000,size),lo=V11ContentPosition.clamp(-1000,size);
                ok(hi>lo);ok(V11ContentPosition.valid(hi,size));ok(V11ContentPosition.valid(lo,size));
                eq(V11ContentPosition.nudge(hi,size,1,pixels),hi);
                eq(V11ContentPosition.nudge(lo,size,-1,pixels),lo);
            }
        }
        ok(!V11ContentPosition.valid(Double.NaN,100));ok(!V11ContentPosition.valid(0,101));
        System.out.println("TOTAL "+checks+" PASS");
    }
}
