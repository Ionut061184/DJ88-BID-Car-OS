package ro.dj88bid.quantumeditor;

/** Normalized geometry for a native editor. No WebView dependency. */
public final class NativeGeometry {
 public static final float MIN = 0.02f;
 public final float x,y,w,h;
 public NativeGeometry(float x,float y,float w,float h){
  this.w=clamp(w,MIN,1);this.h=clamp(h,MIN,1);
  this.x=clamp(x,0,1-this.w);this.y=clamp(y,0,1-this.h);
 }
 private static float clamp(float v,float lo,float hi){
  if(Float.isNaN(v)||Float.isInfinite(v))return lo;
  return Math.max(lo,Math.min(hi,v));
 }
 public NativeGeometry move(float dx,float dy){return new NativeGeometry(x+dx,y+dy,w,h);}
 public NativeGeometry resize(float dx,float dy){return new NativeGeometry(x,y,clamp(w+dx,MIN,1-x),clamp(h+dy,MIN,1-y));}
 public static float fraction(float pixels,int dimension){return dimension>0?pixels/dimension:0;}
}
