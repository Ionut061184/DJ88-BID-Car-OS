package ro.dj88bid.car;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import org.json.*;
import java.util.ArrayDeque;

/** Native editable scene. Source V11 uses percentage geometry and a 25 x 25 initial box. */
public final class NativeV11Canvas extends View {
    private JSONObject state;
    private JSONObject selected;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayDeque<String> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    private final SharedPreferences prefs;
    private final Runnable outside;
    private final NativeV11Art art;
    private String propertyBefore;
    private boolean preview=false,drag=false,resize=false,moved=false;
    private int pointer=-1;
    private float downX,downY,x0,y0,w0,h0;
    private String before;
    public NativeV11Canvas(Context ctx,Runnable outside,NativeV11Art art){
        super(ctx);this.outside=outside;this.art=art;prefs=ctx.getSharedPreferences("dj88_v11_native_theme",Context.MODE_PRIVATE);state=fresh();setFocusable(true);
    }
    private static void set(JSONObject j,String key,Object value){try{j.put(key,value);}catch(JSONException ex){throw new IllegalStateException(ex);}}
    private static JSONObject parse(String s){try{return new JSONObject(s);}catch(Exception ex){return null;}}
    private static JSONObject page(String name){JSONObject p=new JSONObject();set(p,"name",name);set(p,"boxes",new JSONArray());return p;}
    private static JSONObject fresh(){JSONObject j=new JSONObject();set(j,"version",1);set(j,"page",0);set(j,"pages",new JSONArray().put(page("Home")));return j;}
    private JSONArray pages(){return state.optJSONArray("pages");}
    private int pageIndex(){return state.optInt("page",0);}
    private JSONObject current(){return pages().optJSONObject(pageIndex());}
    private JSONArray boxes(){return current().optJSONArray("boxes");}
    private static boolean valid(JSONObject j){
        if(j==null||j.optInt("version")!=1)return false;
        JSONArray pages=j.optJSONArray("pages");int idx=j.optInt("page",-1);
        if(pages==null||pages.length()<1||pages.length()>30||idx<0||idx>=pages.length())return false;
        for(int i=0;i<pages.length();i++){
            JSONObject page=pages.optJSONObject(i);JSONArray a=page==null?null:page.optJSONArray("boxes");
            if(a==null||a.length()>150)return false;
            for(int k=0;k<a.length();k++){JSONObject b=a.optJSONObject(k);if(b==null)return false;
                for(String f:new String[]{"x","y","w","h"}){double v=b.optDouble(f,Double.NaN);if(Double.isNaN(v)||Double.isInfinite(v)||v<0||v>100)return false;}
                if(b.optDouble("w")<2||b.optDouble("h")<2||b.optDouble("x")+b.optDouble("w")>100.01||b.optDouble("y")+b.optDouble("h")>100.01)return false;
            }
        }return true;
    }
    private void remember(String prior){undo.push(prior);while(undo.size()>60)undo.removeLast();redo.clear();}
    private void snapshot(){remember(state.toString());}
    private void changed(){invalidate();}
    private void deselect(){selected=null;changed();}
    public void loadSaved(){JSONObject j=parse(prefs.getString("saved",""));if(valid(j))state=j;deselect();}
    public boolean save(){String old=prefs.getString("saved",null);SharedPreferences.Editor e=prefs.edit();if(old!=null)e.putString("previous",old);return e.putString("saved",state.toString()).commit();}
    public void recover(){JSONObject j=parse(prefs.getString("previous",prefs.getString("saved","")));if(valid(j)){snapshot();state=j;deselect();}}
    public void reset(){snapshot();state=fresh();deselect();}
    public void undo(){if(undo.isEmpty())return;redo.push(state.toString());state=parse(undo.pop());deselect();}
    public void redo(){if(redo.isEmpty())return;undo.push(state.toString());state=parse(redo.pop());deselect();}
    public boolean hasSelection(){return selected!=null;}
    public String selectedText(){return selected==null?"":selected.optString("text");}
    public void editText(String text){if(selected==null)return;snapshot();set(selected,"kind","text");set(selected,"text",text);changed();}
    public void add(String kind,int variant){if(boxes().length()>=150)return;snapshot();JSONObject b=new JSONObject();set(b,"kind",kind);set(b,"variant",variant);set(b,"text",kind.equals("text")?"DJ88 BID":"");set(b,"x",35);set(b,"y",35);set(b,"w",25);set(b,"h",25);boxes().put(b);preview=false;selected=b;changed();}
    public boolean isDiamond(){return selected!=null&&"diamond".equals(selected.optString("kind"));}
    public int diamondValue(String field,int fallback){return isDiamond()?selected.optInt(field,fallback):fallback;}
    public void beginPropertyEdit(){propertyBefore=state.toString();}
    public void setDiamondValue(String field,int value){if(isDiamond()&&(field.equals("rim")||field.equals("glass"))){set(selected,field,Math.max(0,Math.min(100,value)));changed();}}
    public void endPropertyEdit(){if(propertyBefore!=null&&!propertyBefore.equals(state.toString()))remember(propertyBefore);propertyBefore=null;}
    public void addDiamond(String key,float ratio){
        if(boxes().length()>=150||getWidth()<=0||getHeight()<=0||ratio<=0)return;
        snapshot();JSONObject b=new JSONObject();set(b,"kind","diamond");set(b,"preset",key);set(b,"glass",72);set(b,"rim",100);
        float h=Math.min(32f,32f*getWidth()/getHeight()/ratio),w=h*getHeight()/getWidth()*ratio;
        w=Math.max(2,w);h=Math.max(2,h);
        set(b,"x",(100-w)/2);set(b,"y",(100-h)/2);set(b,"w",w);set(b,"h",h);
        boxes().put(b);preview=false;selected=b;changed();
    }
    public void delete(){if(selected==null)return;for(int i=0;i<boxes().length();i++)if(boxes().optJSONObject(i)==selected){snapshot();boxes().remove(i);break;}deselect();}
    public int pageCount(){return pages().length();}
    public String pageName(int i){return pages().optJSONObject(i).optString("name");}
    public void goPage(int i){if(i>=0&&i<pageCount()){set(state,"page",i);deselect();}}
    public void addPage(){if(pageCount()>=30)return;snapshot();pages().put(page("Pagina "+(pageCount()+1)));goPage(pageCount()-1);}
    public void deletePage(){if(pageCount()<=1)return;snapshot();pages().remove(pageIndex());goPage(Math.max(0,pageIndex()-1));}
    public void movePage(int delta){int i=pageIndex(),j=i+delta;if(j<0||j>=pageCount())return;snapshot();JSONObject a=pages().optJSONObject(i),b=pages().optJSONObject(j);try{pages().put(i,b);pages().put(j,a);}catch(JSONException e){throw new IllegalStateException(e);}goPage(j);}
    public void togglePreview(){preview=!preview;deselect();}
    private float dp(float n){return n*getResources().getDisplayMetrics().density;}
    private float val(JSONObject b,String k){return (float)b.optDouble(k);}
    private RectF rect(JSONObject b){float w=getWidth()/100f,h=getHeight()/100f,x=val(b,"x"),y=val(b,"y");return new RectF(x*w,y*h,(x+val(b,"w"))*w,(y+val(b,"h"))*h);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);
        for(int i=0;i<boxes().length();i++){JSONObject b=boxes().optJSONObject(i);RectF r=rect(b);
            if(b.optString("kind").equals("diamond"))art.draw(c,r,b.optString("preset"),b.optInt("glass",72),b.optInt("rim",100),false);
            if(b.optString("kind").equals("text")){
                c.save();c.clipRect(r);p.setColor(0xfffff3e8);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(dp(9),r.height()*.28f));String text=b.optString("text");while(p.measureText(text)>r.width()*.96f&&p.getTextSize()>dp(7))p.setTextSize(p.getTextSize()-1);c.drawText(text,r.centerX(),r.centerY()-(p.ascent()+p.descent())/2,p);c.restore();
            }
            if(b==selected&&!preview){p.setColor(0xff5be2ef);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.5f));c.drawRect(r,p);p.setColor(0xffed281c);p.setStrokeWidth(dp(2));float d=dp(5);for(float x:new float[]{r.left,r.right})for(float y:new float[]{r.top,r.bottom})c.drawRect(x-d,y-d,x+d,y+d,p);}
        }
    }
    private static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    private int edgeX,edgeY;
    @Override public boolean onTouchEvent(MotionEvent e){
        if(getWidth()<=0||getHeight()<=0)return false;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            pointer=e.getPointerId(0);downX=e.getX();downY=e.getY();drag=false;resize=false;moved=false;edgeX=edgeY=0;
            if(preview)return true;
            if(selected!=null){RectF r=rect(selected);float d=dp(24);
                edgeX=Math.abs(downX-r.left)<=d?-1:Math.abs(downX-r.right)<=d?1:0;edgeY=Math.abs(downY-r.top)<=d?-1:Math.abs(downY-r.bottom)<=d?1:0;
                resize=edgeX!=0&&edgeY!=0;
            }
            if(!resize){selected=null;for(int i=boxes().length()-1;i>=0;i--){JSONObject b=boxes().optJSONObject(i);if(rect(b).contains(downX,downY)){selected=b;break;}}}
            if(selected==null){outside.run();changed();return true;}
            before=state.toString();x0=val(selected,"x");y0=val(selected,"y");w0=val(selected,"w");h0=val(selected,"h");drag=true;changed();return true;
        }
        if(action==MotionEvent.ACTION_MOVE&&drag&&selected!=null){
            int i=e.findPointerIndex(pointer);if(i<0)return true;float dx=e.getX(i)-downX,dy=e.getY(i)-downY;if(!moved&&Math.hypot(dx,dy)<dp(3))return true;
            moved=true;dx=dx*100/getWidth();dy=dy*100/getHeight();
            if(resize){float left=edgeX<0?clamp(x0+dx,0,x0+w0-2):x0,right=edgeX>0?clamp(x0+w0+dx,x0+2,100):x0+w0;float top=edgeY<0?clamp(y0+dy,0,y0+h0-2):y0,bottom=edgeY>0?clamp(y0+h0+dy,y0+2,100):y0+h0;set(selected,"x",left);set(selected,"y",top);set(selected,"w",right-left);set(selected,"h",bottom-top);}
            else{set(selected,"x",clamp(x0+dx,0,100-w0));set(selected,"y",clamp(y0+dy,0,100-h0));}
            changed();return true;
        }
        if(action==MotionEvent.ACTION_CANCEL){if(drag&&moved){state=parse(before);deselect();}drag=false;pointer=-1;return true;}
        if(action==MotionEvent.ACTION_UP||(action==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(e.getActionIndex())==pointer)){
            if(drag&&moved)remember(before);else if(selected==null&&action==MotionEvent.ACTION_UP){float dx=e.getX()-downX,dy=e.getY()-downY;if(Math.abs(dx)>dp(55)&&Math.abs(dx)>Math.abs(dy))goPage(pageIndex()+(dx<0?1:-1));}
            drag=false;pointer=-1;changed();return true;
        }return true;
    }
}
