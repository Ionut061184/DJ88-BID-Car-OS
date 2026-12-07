package ro.dj88bid.quantumeditor;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.ArrayList;

public final class NativeCanvas extends View {
 public static final class Item {
  public final String kind;
  public NativeGeometry g;
  public boolean interactive;
  public Item(String kind,NativeGeometry g){this.kind=kind;this.g=g;}
 }
 private final ArrayList<Item> items=new ArrayList<>();
 private final Paint paint=new Paint(3);
 private Item selected;
 private float lastX,lastY,pinchSpan;
 private boolean resizing,pinching;
 private int active=-1;
 public NativeCanvas(Context context){super(context);setFocusable(true);}
 public void addItem(String kind){selected=new Item(kind,new NativeGeometry(.35f,.35f,.3f,.3f));items.add(selected);invalidate();}
 public void setInteractive(boolean value){if(selected!=null)selected.interactive=value;invalidate();}
 private RectF bounds(Item i){return new RectF(i.g.x*getWidth(),i.g.y*getHeight(),(i.g.x+i.g.w)*getWidth(),(i.g.y+i.g.h)*getHeight());}
 private float dp(float n){return n*getResources().getDisplayMetrics().density;}
 @Override protected void onDraw(Canvas c){
 super.onDraw(c);
 for(Item i:items){
 RectF r=bounds(i);
 if(i==selected&&!i.interactive){
 paint.setColor(Color.LTGRAY);paint.setStyle(Paint.Style.FILL);
 c.drawCircle(r.right,r.bottom,dp(3),paint);
 }
 }
 }
 private float span(MotionEvent e){return (float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));}
 @Override public boolean onTouchEvent(MotionEvent e){
 if(getWidth()==0||getHeight()==0)return false;
 switch(e.getActionMasked()){
 case MotionEvent.ACTION_DOWN:
 lastX=e.getX();lastY=e.getY();active=e.getPointerId(0);resizing=false;pinching=false;
 if(selected!=null&&!selected.interactive){RectF r=bounds(selected);float h=dp(24);
 if(Math.abs(lastX-r.right)<=h&&Math.abs(lastY-r.bottom)<=h){resizing=true;return true;}}
 selected=null;
 for(int k=items.size()-1;k>=0;k--){Item i=items.get(k);if(bounds(i).contains(lastX,lastY)){selected=i;break;}}
 invalidate();return true;
 case MotionEvent.ACTION_POINTER_DOWN:
 if(selected!=null&&!selected.interactive&&e.getPointerCount()==2){pinchSpan=span(e);pinching=true;}return true;
 case MotionEvent.ACTION_MOVE:
 if(selected==null||selected.interactive)return true;
 NativeGeometry g=selected.g;
 if(pinching&&e.getPointerCount()>=2){float s=span(e);if(pinchSpan>1&&s>1){float f=s/pinchSpan;float w=Math.min(1,Math.max(NativeGeometry.MIN,g.w*f)),h=Math.min(1,Math.max(NativeGeometry.MIN,g.h*f));selected.g=new NativeGeometry(g.x+(g.w-w)/2,g.y+(g.h-h)/2,w,h);}pinchSpan=s;}
 else {int p=e.findPointerIndex(active);if(p<0)return true;float x=e.getX(p),y=e.getY(p);float dx=(x-lastX)/getWidth(),dy=(y-lastY)/getHeight();selected.g=resizing?g.resize(dx,dy):g.move(dx,dy);lastX=x;lastY=y;}
 invalidate();return true;
 case MotionEvent.ACTION_POINTER_UP:
 pinching=false;int survivor=e.getActionIndex()==0?1:0;active=e.getPointerId(survivor);lastX=e.getX(survivor);lastY=e.getY(survivor);resizing=false;return true;
 case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:active=-1;pinching=false;resizing=false;invalidate();return true;
 default:return true;
 }
 }
}
