package ro.dj88bid.car;
public final class NativeV11VehicleStateTest {
    private static int n;
    private static void check(boolean ok){n++;if(!ok)throw new AssertionError("Check "+n);}
    public static void main(String[] args){
        NativeV11VehicleState s=new NativeV11VehicleState();
        for(int p=0;p<6;p++)check(s.get(p,0)==-1);
        for(int mask=0;mask<64;mask++){
            s.clear();s.observe(63,mask,100);
            for(int p=0;p<6;p++){
                int expected=(mask>>p)&1;
                check(s.get(p,100)==expected);
                check(s.matches(NativeV11VehicleState.key(p,expected),100));
                check(!s.matches(NativeV11VehicleState.key(p,1-expected),100));
                check(!s.matches(NativeV11VehicleState.key(p,-1),100));
            }
        }
        s.clear();s.observe(1,1,100);
        for(int p=1;p<6;p++)check(s.get(p,100)==-1);
        s.observe(2,0,200);check(s.get(0,200)==1);check(s.get(1,200)==0);
        s.observe(1,0,99);check(s.get(0,200)==1);
        s.observe(1,0,300);check(s.get(0,300)==0);
        check(s.get(0,5300)==0);check(s.get(0,5301)==-1);
        check(s.get(1,5301)==-1);
        s.clear();check(s.get(0,300)==-1);
        boolean invalid=false;try{s.observe(1,2,100);}catch(IllegalArgumentException ex){invalid=true;}
        check(invalid);check(!s.matches("vehicle_unknown",100));
        System.out.println("TOTAL "+n+" PASS (normalized vehicle state; no CAN hardware)");
    }
}
