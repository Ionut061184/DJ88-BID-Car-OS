package ro.dj88bid.car;
import java.io.*;
import java.util.Locale;
/** Reads only explicitly labelled CPU thermal zones; never guesses from battery. */
final class NativeV11CpuTemperature {
    static double read(){
        File[] zones=new File("/sys/class/thermal").listFiles((dir,name)->name.matches("thermal_zone[0-9]+"));
        double highest=Double.NaN;
        if(zones==null)return highest;
        for(File zone:zones){
            try{
                String type=line(new File(zone,"type")).trim().toLowerCase(Locale.ROOT);
                if(!type.matches("(cpu|cpu[-_ ]?[0-9]+|cpu[-_ ]?(thermal|temp|temperature|big|little|cluster[0-9]*|[0-9]+[-_ ]?thermal))"))continue;
                double raw=Double.parseDouble(line(new File(zone,"temp")).trim());
                // Linux thermal sysfs exposes millidegrees Celsius.
                double c=raw/1000.0;
                if(Double.isFinite(c)&&c>=-20&&c<=150)highest=Double.isNaN(highest)?c:Math.max(highest,c);
            }catch(IOException|RuntimeException ignored){}
        }
        return highest;
    }
    private static String line(File f)throws IOException{try(BufferedReader r=new BufferedReader(new FileReader(f))){String s=r.readLine();return s==null?"":s;}}
    private NativeV11CpuTemperature(){}
}
