package ro.dj88bid.car;
import static ro.dj88bid.car.V11MediaControls.*;
public final class V11Local8BTest {
 static int n;
 static void check(boolean b,String label){if(!b)throw new AssertionError(label);n++;System.out.println("PASS "+label);}
 public static void main(String[] args){
    V11MediaSnapshot off=V11MediaSnapshot.unavailable(false), playing=new V11MediaSnapshot(true,true,true,true,"Song","Artist",1000,10000), paused=new V11MediaSnapshot(true,true,false,true,"Song","Artist",1000,10000);
    check(decide(off,PLAY,"p_play")==Command.NONE,"no commands without access");
    check(decide(playing,PAUSE,"p_play")==Command.PAUSE,"pause supported");check(decide(paused,PLAY,"p_play")==Command.PLAY,"play supported");check(decide(playing,PLAY,"p_play")==Command.NONE,"unsupported pause rejected");
    check(decide(playing,NEXT,"p_next")==Command.NEXT,"next supported");check(decide(playing,PREVIOUS,"p_prew")==Command.PREVIOUS,"previous supported");check(decide(playing,0,"p_next")==Command.NONE,"unsupported next rejected");check(decide(playing,SEEK,"p_progress")==Command.SEEK,"seek supported");check(decide(playing,0,"p_progress")==Command.NONE,"unsupported seek rejected");check(decide(playing,TOGGLE,"p_play")==Command.TOGGLE,"toggle capability distinguished");
    check(extrapolate(1000,10000,100,1100,1,true)==2000,"live playback progress");check(extrapolate(1000,10000,100,1100,1,false)==1000,"paused progress stable");check(extrapolate(9000,10000,100,5100,1,true)==10000,"progress clamped");check(extrapolate(-1,10000,100,1100,1,true)==-1,"unknown position preserved");check(extrapolate(1000,10000,200,100,1,true)==1000,"future update rejected");check(extrapolate(1000,10000,100,1100,Float.NaN,true)==1000,"invalid speed ignored");
    V11SystemSnapshot s=new V11SystemSnapshot(V11SystemSnapshot.State.ON,V11SystemSnapshot.State.UNKNOWN,50,100,128,5,10);
    check(s.label("a_wi_fi").equals("ON"),"wifi actual state");check(s.label("a_bluetooth").equals("—"),"bluetooth unknown");check(s.label("a_battery").equals("50%"),"battery percent");check(s.label("a_light").equals("50%"),"brightness percent");check(s.label("p_vol_max").equals("50%"),"volume percent");check(s.label("a_cput").equals("—"),"no invented CPU temperature");
    check(V11SystemSnapshot.percent(-1,100)==-1,"invalid level");check(V11SystemSnapshot.percent(101,100)==-1,"overrange rejected");check(V11SystemSnapshot.percent(0,0)==-1,"invalid scale");check(V11SystemSnapshot.duration(3661000).equals("01:01:01"),"trip duration formatting");check(V11SystemSnapshot.mediaTime(65000).equals("1:05"),"song time formatting");check(V11SystemSnapshot.mediaTime(-1).equals("—"),"unknown song time");
    V11TripMetrics t=new V11TripMetrics();check(V11SystemSnapshot.tripValue(t,"c_speed_max").equals("—"),"unobserved speed unknown");t.accept(1000,10);t.accept(2000,10);check(V11SystemSnapshot.tripValue(t,"c_speed_max").equals("36.0 km/h"),"maximum speed label");check(V11SystemSnapshot.tripValue(t,"c_average_speed").equals("36.0 km/h"),"mean speed label");check(V11SystemSnapshot.tripValue(t,"c_time_work").equals("00:00:01"),"travel time label");check(V11SystemSnapshot.tripValue(t,"c_0_100_time").equals("—"),"unsupported acceleration not simulated");
    System.out.println("TOTAL "+n+" PASS");
 }
}
