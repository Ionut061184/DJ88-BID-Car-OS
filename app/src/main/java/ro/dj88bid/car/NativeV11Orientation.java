package ro.dj88bid.car;

import android.content.Context;
import android.hardware.*;
import android.view.*;

/** Device orientation only. A magnetic heading is not a GPS course or calibrated vehicle tilt. */
final class NativeV11Orientation implements SensorEventListener {
    interface Sink {void accept(float heading,float pitch,float roll);}
    private final SensorManager manager;
    private final WindowManager window;
    private final Sink sink;
    private final float[] matrix=new float[9],remapped=new float[9],angles=new float[3];
    private boolean running;
    NativeV11Orientation(Context context,Sink sink){manager=(SensorManager)context.getSystemService(Context.SENSOR_SERVICE);window=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);this.sink=sink;}
    void start(){
        if(running||manager==null)return;
        Sensor sensor=manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if(sensor!=null)try{running=manager.registerListener(this,sensor,100000);}catch(RuntimeException ignored){}
    }
    void stop(){if(manager!=null)manager.unregisterListener(this);running=false;sink.accept(Float.NaN,Float.NaN,Float.NaN);}
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
    @Override public void onSensorChanged(SensorEvent event){
        if(!running||event.values.length<3)return;
        try{
            SensorManager.getRotationMatrixFromVector(matrix,event.values);
            int x=SensorManager.AXIS_X,y=SensorManager.AXIS_Y;
            int rotation=window==null?Surface.ROTATION_0:window.getDefaultDisplay().getRotation();
            if(rotation==Surface.ROTATION_90){x=SensorManager.AXIS_Y;y=SensorManager.AXIS_MINUS_X;}
            else if(rotation==Surface.ROTATION_180){x=SensorManager.AXIS_MINUS_X;y=SensorManager.AXIS_MINUS_Y;}
            else if(rotation==Surface.ROTATION_270){x=SensorManager.AXIS_MINUS_Y;y=SensorManager.AXIS_X;}
            if(!SensorManager.remapCoordinateSystem(matrix,x,y,remapped))return;
            SensorManager.getOrientation(remapped,angles);
            float heading=event.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE?Float.NaN:(float)((Math.toDegrees(angles[0])+360)%360);
            sink.accept(heading,(float)Math.toDegrees(angles[1]),(float)Math.toDegrees(angles[2]));
        }catch(RuntimeException ignored){}
    }
}
