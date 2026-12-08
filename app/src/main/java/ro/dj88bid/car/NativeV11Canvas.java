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
    private int layerIndex=0;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint decorationPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint assetPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final ArrayDeque<String> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    private final SharedPreferences prefs;
    private final Runnable outside;
    interface ActionHandler { void run(JSONObject action); }
    private final ActionHandler actions;
    private final NativeV11Art art;
    private final NativeV11Images images;
    private final NativeV11Animations animations;
    private final NativeV11Instruments instruments;
    private String propertyBefore;
    private boolean preview=false,drag=false,resize=false,moved=false;
    private int pointer=-1;
    private float downX,downY,x0,y0,w0,h0;
    private String before;
    public NativeV11Canvas(Context ctx,Runnable outside,NativeV11Art art,ActionHandler actions,NativeV11Instruments instruments,NativeV11TextureCache textures){
        super(ctx);this.iconCache=textures;this.outside=outside;this.art=art;this.images=new NativeV11Images(ctx,textures);this.animations=new NativeV11Animations(ctx,this);this.actions=actions;this.instruments=instruments;prefs=ctx.getSharedPreferences("dj88_v11_native_theme",Context.MODE_PRIVATE);state=fresh();setFocusable(true);
    }
    private static void set(JSONObject j,String key,Object value){try{j.put(key,value);}catch(JSONException ex){throw new IllegalStateException(ex);}}
    private static JSONObject parse(String s){try{return new JSONObject(s);}catch(Exception ex){return null;}}
    private static JSONObject page(String name){JSONObject p=new JSONObject();set(p,"name",name);set(p,"boxes",new JSONArray());return p;}
    private static JSONObject fresh(){JSONObject j=new JSONObject();set(j,"version",1);set(j,"page",0);set(j,"pages",new JSONArray().put(page("Home")));return j;}
    private JSONArray pages(){return state.optJSONArray("pages");}
    private int pageIndex(){return state.optInt("page",0);}
    private JSONObject current(){return pages().optJSONObject(pageIndex());}
    private JSONArray boxes(){return current().optJSONArray("boxes");}
    static boolean valid(JSONObject j){
        if(j==null||j.optInt("version")!=1)return false;
        JSONArray pages=j.optJSONArray("pages");int idx=j.optInt("page",-1);
        if(pages==null||pages.length()<1||pages.length()>30||idx<0||idx>=pages.length())return false;
        for(int i=0;i<pages.length();i++){
            JSONObject page=pages.optJSONObject(i);JSONArray a=page==null?null:page.optJSONArray("boxes");
            if(a==null||a.length()>150)return false;
            for(int k=0;k<a.length();k++){JSONObject b=a.optJSONObject(k);if(b==null)return false;
                double boxOpacity=b.optDouble("opacity",1);if(!Double.isFinite(boxOpacity)||boxOpacity<0||boxOpacity>1)return false;
                for(String f:new String[]{"x","y","w","h"}){double v=b.optDouble(f,Double.NaN);if(Double.isNaN(v)||Double.isInfinite(v)||v<0||v>100)return false;}
                if(b.optDouble("w")<2||b.optDouble("h")<2||b.optDouble("x")+b.optDouble("w")>100.01||b.optDouble("y")+b.optDouble("h")>100.01)return false;
                JSONObject smartConfig=b.optJSONObject("smart");if(smartConfig!=null&&(!V11ContentPosition.valid(smartConfig.optDouble("x",0),smartConfig.optDouble("w",100))||!V11ContentPosition.valid(smartConfig.optDouble("y",0),smartConfig.optDouble("h",100))))return false;
                if(b.has("groups")){JSONArray groups=b.optJSONArray("groups");if(groups==null||groups.length()<1||groups.length()>30)return false;
                    for(int gi=0;gi<groups.length();gi++){JSONObject group=groups.optJSONObject(gi);JSONArray layers=group==null?null:group.optJSONArray("layers");if(layers==null||layers.length()>100)return false;
                        for(int li=0;li<layers.length();li++){JSONObject layer=layers.optJSONObject(li);if(layer==null)return false;
                            if(layer.has("favorites")){JSONArray favorites=layer.optJSONArray("favorites");if(favorites==null||favorites.length()>30)return false;for(int f=0;f<favorites.length();f++){JSONObject app=favorites.optJSONObject(f);if(app==null||!app.optString("action").equals("Your application")||app.optString("target").length()>512)return false;}}
                            double x=layer.optDouble("x",0),y=layer.optDouble("y",0),w=layer.optDouble("w",100),h=layer.optDouble("h",100),opacity=layer.optDouble("opacity",1);
                            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(w)||!Double.isFinite(h)||!Double.isFinite(opacity)||w<0||h<0||w>100.01||h>100.01||!V11ContentPosition.valid(x,w)||!V11ContentPosition.valid(y,h)||opacity<0||opacity>1)return false;
                        }
                    }
                }
            }
        }return true;
    }
    private static void limitHistory(ArrayDeque<String> stack){long chars=0;for(String s:stack)chars+=s.length();while(stack.size()>1&&(stack.size()>60||chars>4_000_000L)){chars-=stack.removeLast().length();}}
    private void remember(String prior){if(prior==null||prior.equals(undo.peek()))return;undo.push(prior);limitHistory(undo);redo.clear();}
    private void snapshot(){remember(state.toString());}
    private void changed(){invalidate();}
    private void deselect(){selected=null;layerIndex=0;editContent=false;changed();}
    public int theme(){return Math.max(1,Math.min(3,state.optInt("theme",2)));}
    public void setTheme(int theme){if(theme<1||theme>3||theme==theme())return;snapshot();set(state,"theme",theme);changed();}
    String exportTheme(){if(!valid(state))throw new IllegalStateException("Temă invalidă");return state.toString();}
    boolean importTheme(JSONObject candidate){if(!valid(candidate))return false;snapshot();state=candidate;preview=false;deselect();return true;}
    public void loadSaved(){JSONObject j=parse(prefs.getString("saved",""));if(!valid(j))j=parse(prefs.getString("previous",""));if(valid(j))state=j;deselect();}
    public boolean save(){if(!valid(state))return false;String old=prefs.getString("saved",null),next=state.toString();if(next.equals(old))return true;SharedPreferences.Editor e=prefs.edit();if(valid(parse(old)))e.putString("previous",old);return e.putString("saved",next).commit();}
    public void recover(){JSONObject j=parse(prefs.getString("previous",prefs.getString("saved","")));if(valid(j)){snapshot();state=j;deselect();}}
    public void reset(){snapshot();state=fresh();deselect();}
    public void undo(){if(undo.isEmpty())return;redo.push(state.toString());limitHistory(redo);state=parse(undo.pop());deselect();}
    public void redo(){if(redo.isEmpty())return;undo.push(state.toString());limitHistory(undo);state=parse(redo.pop());deselect();}
    public boolean hasSelection(){return selected!=null;}
    public String selectedText(){JSONObject l=layer();return l==null?"":l.optString("text");}
    public void editText(String text){JSONObject l=layer();if(l==null||!l.optString("kind").equals("text"))return;snapshot();set(l,"text",text);changed();}
    public void add(String kind,int variant){if(boxes().length()>=150)return;snapshot();JSONObject b=new JSONObject();set(b,"kind",kind);set(b,"variant",variant);set(b,"text",kind.equals("text")?"DJ88 BID":"");set(b,"x",35);set(b,"y",35);set(b,"w",25);set(b,"h",25);boxes().put(b);preview=false;selected=b;layerIndex=0;changed();}
    public boolean isDiamond(){JSONObject l=layer();return l!=null&&"diamond".equals(l.optString("kind"));}
    public int diamondValue(String field,int fallback){return isDiamond()?layer().optInt(field,fallback):fallback;}
    public void beginPropertyEdit(){propertyBefore=state.toString();}
    public void setDiamondValue(String field,int value){if(isDiamond()&&(field.equals("rim")||field.equals("glass"))){set(layer(),field,Math.max(0,Math.min(100,value)));changed();}}
    public void endPropertyEdit(){if(propertyBefore!=null&&!propertyBefore.equals(state.toString()))remember(propertyBefore);propertyBefore=null;}
    public void addDiamond(String key,float ratio){
        if(boxes().length()>=150||getWidth()<=0||getHeight()<=0||ratio<=0)return;
        snapshot();JSONObject b=new JSONObject();set(b,"kind","diamond");set(b,"preset",key);set(b,"glass",72);set(b,"rim",100);
        float h=Math.min(32f,32f*getWidth()/getHeight()/ratio),w=h*getHeight()/getWidth()*ratio;
        w=Math.max(2,w);h=Math.max(2,h);
        set(b,"x",(100-w)/2);set(b,"y",(100-h)/2);set(b,"w",w);set(b,"h",h);
        boxes().put(b);preview=false;selected=b;layerIndex=0;changed();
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
        animations.beginFrame();
        drawBackground(c);
        for(int i=0;i<boxes().length();i++){JSONObject b=boxes().optJSONObject(i);RectF r=rect(b);
            if(r.isEmpty()||r.right<0||r.bottom<0||r.left>getWidth()||r.top>getHeight())continue;
            int boxAlpha=(int)Math.round(255*Math.max(0,Math.min(1,b.optDouble("opacity",1))));
            boolean composited=boxAlpha<255;
            if(composited)c.saveLayerAlpha(r,boxAlpha);
            JSONObject advanced=b.optJSONObject("bidShape");Path outline=advanced==null?null:NativeV11Shape.outline(r,advanced);
            if(advanced!=null){
                backdrop.refract(c,r,outline,advanced);
                NativeV11Shape.surface(c,r,advanced,outline,getResources().getDisplayMetrics().density);
                backdrop.reflect(c,r,outline,advanced);
                if(advanced.optString("fill").equals("image")){c.save();c.clipPath(outline);images.draw(c,r,advanced.optString("imageKey"),advanced.optString("fit","contain"),Math.round(advanced.optInt("alpha",100)*2.55f));c.restore();}
            }
            if(advanced==null&&!b.optString("style","none").equals("none")){
                p.setStyle(Paint.Style.FILL);p.setColor(b.optInt("boxColor",resolvedColor("widget")));
                if(b.optString("style").equals("round"))c.drawOval(r,p);
                else if(b.optString("style").equals("soft"))c.drawRoundRect(r,dp(18),dp(18),p);
                else c.drawRect(r,p);
            }
            c.save();c.clipRect(r);if(advanced!=null&&advanced.optBoolean("clip",true))c.clipPath(outline);
            JSONObject smart=b.optJSONObject("smart");
            if(smart!=null){
                RectF sr=layerRect(r,smart);
                p.setStyle(Paint.Style.FILL);p.setColor(0xc0182028);c.drawRoundRect(sr,dp(9),dp(9),p);
                p.setColor(0xffeffaff);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(dp(9),Math.min(dp(17),sr.height()/6)));
                String label=smart.optString("label","Smart Container");
                while(p.measureText(label)>sr.width()*.9f&&p.getTextSize()>dp(7))p.setTextSize(p.getTextSize()-1);
                c.save();c.clipRect(sr);c.drawText(label,sr.centerX(),sr.centerY()-dp(4),p);
                p.setTextSize(dp(10));c.drawText(smart.optString("kind").equals("localVideo")?"Video local":smart.optString("kind").equals("nativeMap")?"Deschide harta":smart.optString("kind").equals("androidWidget")?"Deschide widgetul":"Deschide aplicația",sr.centerX(),sr.centerY()+dp(14),p);c.restore();
            }
            JSONArray layers=activeLayers(b);
            for(int li=0;li<layers.length();li++){JSONObject l=layers.optJSONObject(li);if(l==null)continue;String show=l.optString("show","none");if(preview&&!eventMatches(show))continue;RectF lr=layerRect(r,l);if(lr.isEmpty()||lr.right<0||lr.bottom<0||lr.left>getWidth()||lr.top>getHeight())continue;int alpha=Math.max(0,Math.min(255,Math.round((float)l.optDouble("opacity",1)*255)));if(alpha==0)continue;if(alpha==255){c.save();c.clipRect(lr);}else c.saveLayerAlpha(lr,alpha);
            // Draw the same source artwork in its original layout coordinate system, then independently scale X and Y.
            RectF requested=requestedLayerRect(r,l);
            double reference=l.optDouble("renderRatio",requested.width()/Math.max(.001f,requested.height()));
            if(!l.optString("resizeMode","stretch").equals("proportional")&&!isFavorite(l)&&Double.isFinite(reference)&&reference>=.05&&reference<=20){
                float virtualWidth=(float)(lr.height()*reference);
                if(virtualWidth>0&&Math.abs(virtualWidth-lr.width())>.01f){RectF virtual=new RectF(0,0,virtualWidth,lr.height());c.translate(lr.left,lr.top);c.scale(lr.width()/virtualWidth,1);lr=virtual;}
            }
            if((l.optString("kind").equals("o_app")||l.optString("kind").equals("o_app_icon"))||(!images.draw(c,lr,l.optString("imageKey"),l.optString("imageFit","contain"),255)&&!drawOriginalDesign(c,lr,l.optString("designAsset")))){
            if(isFavorite(l))drawFavorites(c,lr,l);
            else if(l.optString("kind").equals("o_app")||l.optString("kind").equals("o_app_icon"))drawAppIcon(c,lr,l,l,!l.optString("kind").equals("o_app_icon")&&l.optBoolean("appShowName",true));
            else if(NativeV11Instruments.supports(l.optString("kind")))instruments.draw(c,lr,l.optString("kind"),theme(),l.optInt("variant"),l.optInt("color",resolvedColor("text")));
            drawDecoration(c,lr,l);
            if(l.optString("kind").equals("diamond"))art.draw(c,lr,l.optString("preset"),l.optInt("glass",72),l.optInt("rim",100),false);
            if(l.optString("kind").equals("text")){
                c.save();c.clipRect(lr);p.setColor(l.optInt("color",resolvedColor("text")));p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create(l.optString("fontFamily","sans-serif"),Typeface.NORMAL));p.setTextSize(Math.max(dp(7),lr.height()*(float)l.optDouble("font",30)/100f));String text=l.optString("text");while(p.measureText(text)>lr.width()*.96f&&p.getTextSize()>dp(7))p.setTextSize(p.getTextSize()-1);c.drawText(text,lr.centerX(),lr.centerY()-(p.ascent()+p.descent())/2,p);c.restore();
            }
            }
            c.restore();}
            c.restore();if(advanced!=null)NativeV11Shape.stroke(c,advanced,outline,getResources().getDisplayMetrics().density);
            if(composited)c.restore();
            if(b==selected&&!preview){RectF handles=editRect();p.setColor(editContent?0xffffcc72:0xff65eaff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));if(editContent)c.drawRect(handles,p);for(float x:new float[]{handles.left,handles.right})for(float y:new float[]{handles.top,handles.bottom})c.drawCircle(x,y,dp(3.5f),p);p.setStyle(Paint.Style.FILL);}
        }
        drawContainerControls(c);
        animations.endFrame();
    }
    private static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    private int edgeX,edgeY;
    private boolean editContent,dragContent;
    private JSONObject dragLayer;
    private float dragUnitW,dragUnitH;
    public boolean editingContent(){return editContent;}
    private JSONObject contentTarget(){JSONObject s=smart();return s!=null?s:layer();}
    public void toggleContentEditing(){if(selected==null||contentTarget()==null)return;editContent=!editContent;changed();}
    private RectF editRect(){JSONObject l=contentTarget();return editContent&&l!=null?layerRect(rect(selected),l):rect(selected);}
    private void rememberRenderRatio(JSONObject l,RectF old){if(l!=null&&!l.has("renderRatio")&&old.width()>0&&old.height()>0)set(l,"renderRatio",Math.max(.05,Math.min(20,old.width()/old.height())));}
    private void rememberContainerRatios(JSONObject b){RectF old=rect(b);JSONArray gs=groups(b);for(int g=0;g<gs.length();g++){JSONArray ls=gs.optJSONObject(g).optJSONArray("layers");for(int i=0;i<ls.length();i++){JSONObject l=ls.optJSONObject(i);if(l!=null)rememberRenderRatio(l,requestedLayerRect(old,l));}}}
    private void moveLayerPixels(int dx,int dy){
        JSONObject l=contentTarget();if(l==null)return;RectF r=rect(selected);if(r.width()<=0||r.height()<=0)return;
        double x=l.optDouble("x",0),y=l.optDouble("y",0),w=l.optDouble("w",100),h=l.optDouble("h",100);
        double nx=V11ContentPosition.nudge(x,w,dx,r.width()),ny=V11ContentPosition.nudge(y,h,dy,r.height());
        if(nx==x&&ny==y)return;if(!fineRepeating)snapshot();set(l,"x",nx);set(l,"y",ny);changed();
    }
    interface ContainerControls { void open(int action); }
    private ContainerControls containerControls;
    void setContainerControls(ContainerControls callback){containerControls=callback;}
    private final Paint controlPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF[] contextButtons={new RectF(),new RectF(),new RectF(),new RectF()};
    private final RectF[] fineButtons={new RectF(),new RectF(),new RectF(),new RectF(),new RectF(),new RectF(),new RectF(),new RectF()};
    private int pressedControl=-1;
    private boolean fineRepeating;
    private String fineBefore;
    private final Runnable repeatFine=new Runnable(){@Override public void run(){
        if(pressedControl<4||selected==null||preview)return;
        fineRepeating=true;fineStep(pressedControl-4);postDelayed(this,45);
    }};
    private void stopFine(){removeCallbacks(repeatFine);if(fineRepeating&&fineBefore!=null&&!fineBefore.equals(state.toString()))remember(fineBefore);fineRepeating=false;fineBefore=null;}
    @Override protected void onDetachedFromWindow(){stopFine();super.onDetachedFromWindow();}
    private void controlRects(){
        if(selected==null||preview)return;
        RectF r=rect(selected);float w=getWidth(),h=getHeight(),d=Math.max(16,Math.min(dp(64),h*.08f)),gap=d*.12f,pad=d*.12f;
        float reserved=Math.min(Math.min(w,h),dp(44))+pad;
        d=Math.min(d,Math.max(8,(Math.min(w,h)-2*reserved-3*gap)/4));gap=d*.12f;pad=d*.12f;
        boolean horizontal=val(selected,"x")+val(selected,"w")>82||val(selected,"y")>35;
        float tw=horizontal?4*d+3*gap:d,th=horizontal?d:4*d+3*gap;
        float x=horizontal?r.left:r.right+gap+pad,y=horizontal?(val(selected,"y")<19?r.bottom+pad:r.top-th-pad):r.top+r.height()*.04f;
        tw=horizontal?4*d+3*gap:d;th=horizontal?d:4*d+3*gap;
        x=clamp(x,reserved,Math.max(reserved,w-tw-reserved));y=clamp(y,h*.15f,Math.max(h*.15f,h-th-reserved));
        for(int i=0;i<4;i++){float l=x+(horizontal?i*(d+gap):0),t=y+(horizontal?0:i*(d+gap));contextButtons[i].set(l,t,l+d,t+d);}
        float cx=w/2,cy=h/2,left=reserved,right=w-reserved-d,top=h*.17f,bottom=h-reserved-d;
        for(int i=0;i<2;i++){
            float xx=cx-d-gap/2+i*(d+gap);
            fineButtons[i].set(xx,top,xx+d,top+d);fineButtons[i+2].set(xx,bottom,xx+d,bottom+d);
            float yy=cy-d-gap/2+i*(d+gap);
            fineButtons[i+4].set(left,yy,left+d,yy+d);fineButtons[i+6].set(right,yy,right+d,yy+d);
        }
        // Keep the entire hit rectangle clear of the contextual controls and other fine buttons.
        for(int i=0;i<8;i++){
            RectF wanted=new RectF(fineButtons[i]);boolean placed=false;
            for(int step=0;step<40&&!placed;step++){
                int shift=step==0?0:((step+1)/2)*(step%2==1?1:-1);
                RectF trial=new RectF(wanted);
                if(i<4)trial.offset(shift*(d+gap),0);else trial.offset(0,shift*(d+gap));
                if(trial.left<reserved||trial.right>w-reserved||trial.top<h*.15f||trial.bottom>h-reserved)continue;
                boolean overlap=false;for(RectF cb:contextButtons){RectF safe=new RectF(cb);safe.inset(-gap,-gap);if(RectF.intersects(trial,safe)){overlap=true;break;}}
                for(int j=0;j<i&&!overlap;j++){RectF safe=new RectF(fineButtons[j]);safe.inset(-gap,-gap);if(RectF.intersects(trial,safe))overlap=true;}
                if(!overlap){fineButtons[i].set(trial);placed=true;}
            }
            if(!placed)fineButtons[i].setEmpty();
        }
    }
    private void drawControl(Canvas canvas,RectF r,String glyph,int color){
        if(r.isEmpty())return;
        Paint q=controlPaint;float radius=r.width()/2;
        q.setStyle(Paint.Style.FILL);q.setColor(0xff101c28);canvas.drawCircle(r.centerX(),r.centerY(),radius,q);
        q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(Math.max(1,r.width()*.055f));q.setColor(0xff80b9ce);canvas.drawCircle(r.centerX(),r.centerY(),radius-q.getStrokeWidth()/2,q);
        q.setStyle(Paint.Style.FILL);q.setColor(color);q.setTypeface(Typeface.DEFAULT);q.setTextAlign(Paint.Align.CENTER);q.setTextSize(r.height()*.62f);canvas.drawText(glyph,r.centerX(),r.centerY()-(q.ascent()+q.descent())/2,q);
    }
    private void drawContainerControls(Canvas canvas){
        if(selected==null||preview)return;controlRects();
        RectF background=new RectF(contextButtons[0]);background.union(contextButtons[3]);background.inset(-contextButtons[0].width()*.12f,-contextButtons[0].width()*.12f);
        Paint q=controlPaint;q.setStyle(Paint.Style.FILL);q.setColor(0xf0101c28);canvas.drawRoundRect(background,contextButtons[0].width()/2,contextButtons[0].width()/2,q);
        q.setStyle(Paint.Style.STROKE);q.setColor(0xffbca58b);q.setStrokeWidth(Math.max(1,contextButtons[0].width()*.045f));canvas.drawRoundRect(background,contextButtons[0].width()/2,contextButtons[0].width()/2,q);
        String[] glyph={"⚙","▣","◧","✥"};
        for(int i=0;i<4;i++)drawControl(canvas,contextButtons[i],glyph[i],i==1?0xffff5348:Color.WHITE);
        String[] arrows={"↑","↓","↓","↑","→","←","←","→"};
        for(int i=0;i<8;i++)drawControl(canvas,fineButtons[i],arrows[i],Color.WHITE);
        RectF r=editRect();q.setColor(editContent?0xffffcc72:0xff65eaff);q.setStyle(Paint.Style.FILL);q.setTextAlign(Paint.Align.CENTER);q.setTextSize(dp(18));
        for(int i=0;i<4;i++){float x=i<2?r.centerX():i==2?r.left:r.right,y=i==0?r.top-dp(6):i==1?r.bottom+dp(6):r.centerY();canvas.drawText(new String[]{"⌃","⌄","‹","›"}[i],x,y-(q.ascent()+q.descent())/2,q);}
    }
    private int hitControl(float x,float y){if(selected==null||preview)return -1;controlRects();for(int i=0;i<4;i++)if(contextButtons[i].contains(x,y))return i;for(int i=0;i<8;i++)if(fineButtons[i].contains(x,y))return i+4;return -1;}
    private void fineStep(int i){
        if(selected==null)return;
        int[] dx={0,0,0,0,1,-1,-1,1},dy={-1,1,1,-1,0,0,0,0};
        if(i>=0&&i<8)moveLayerPixels(dx[i],dy[i]);
    }
    private final java.util.WeakHashMap<JSONObject,Integer> favoritePages=new java.util.WeakHashMap<>();
    private JSONObject favoriteSwipe;
    private RectF favoriteSwipeRect;
    private JSONObject favoriteAt(float x,float y){
        favoriteSwipeRect=null;
        for(int i=boxes().length()-1;i>=0;i--){
            JSONObject b=boxes().optJSONObject(i);RectF r=rect(b);if(!r.contains(x,y))continue;
            if(b.optJSONObject("smart")!=null)return null;
            JSONArray ls=activeLayers(b);
            for(int j=ls.length()-1;j>=0;j--){
                JSONObject l=ls.optJSONObject(j);if(l==null||l.optDouble("opacity",1)<=0||!eventMatches(l.optString("show","none")))continue;
                RectF hit=layerRect(r,l);if(!hit.contains(x,y))continue;
                if(isFavorite(l)){favoriteSwipeRect=hit;return l;}return null;
            }
        }return null;
    }
    private int favoriteSetting(JSONObject l,String key,int fallback,int max){return Math.max(1,Math.min(max,l.optInt(key,fallback)));}
    public int favoriteSetting(String key,int fallback,int max){JSONObject l=layer();return l==null?fallback:favoriteSetting(l,key,fallback,max);}
    public void setFavoriteSetting(String key,int value){JSONObject l=layer();if(l==null||!isFavorite(l))return;int max=key.equals("appCount")?30:8;if(!key.equals("appCount")&&!key.equals("cols")&&!key.equals("rows"))return;snapshot();set(l,key,Math.max(1,Math.min(max,value)));favoritePages.remove(l);changed();}
    public boolean favoriteInfinite(){JSONObject l=layer();return l!=null&&l.optBoolean("infinite",false);}
    public void toggleFavoriteInfinite(){JSONObject l=layer();if(l==null||!isFavorite(l))return;snapshot();set(l,"infinite",!favoriteInfinite());changed();}
    private boolean favoriteHorizontal(JSONObject l){return l.optString("orientation",l.optString("kind").equals("o_favorite_h")?"horizontal":"vertical").equals("horizontal");}
    private int favoriteCapacity(JSONObject l){return Math.min(favoriteSetting(l,"appCount",5,30),favoriteSetting(l,"cols",3,8)*favoriteSetting(l,"rows",2,8));}
    private int favoriteStart(JSONObject l,int count){int cap=favoriteCapacity(l),last=Math.max(0,(count-1)/cap);Integer p=favoritePages.get(l);return Math.max(0,Math.min(last,p==null?0:p))*cap;}
    private void scrollFavorites(JSONObject l,int delta){JSONArray list=visibleFavorites(l);if(list==null||list.length()==0)return;int cap=favoriteCapacity(l),last=(list.length()-1)/cap,p=favoriteStart(l,list.length())/cap+delta;if(l.optBoolean("infinite",false))p=(p+last+1)%(last+1);else p=Math.max(0,Math.min(last,p));favoritePages.put(l,p);changed();}

    @Override public boolean onTouchEvent(MotionEvent e){
        if(getWidth()<=0||getHeight()<=0)return false;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            pointer=e.getPointerId(0);downX=e.getX();downY=e.getY();drag=false;resize=false;moved=false;dragContent=false;dragLayer=null;edgeX=edgeY=0;
            stopFine();pressedControl=-1;favoriteSwipe=null;
            if(!preview&&selected!=null){
                int hit=hitControl(downX,downY);
                if(hit>=0&&hit!=3){pressedControl=hit;if(hit>=4){fineBefore=state.toString();postDelayed(repeatFine,250);}return true;}
                if(hit==3){before=state.toString();x0=val(selected,"x");y0=val(selected,"y");w0=val(selected,"w");h0=val(selected,"h");drag=true;return true;}
            }
            if(preview){favoriteSwipe=favoriteAt(downX,downY);return true;}
            if(selected!=null){RectF r=editRect();float d=Math.min(dp(24),Math.max(dp(4),Math.min(r.width(),r.height())*.22f));
                edgeX=Math.abs(downX-r.left)<=d?-1:Math.abs(downX-r.right)<=d?1:0;edgeY=Math.abs(downY-r.top)<=d?-1:Math.abs(downY-r.bottom)<=d?1:0;
                if(downY<r.top-d||downY>r.bottom+d)edgeX=0;
                if(downX<r.left-d||downX>r.right+d)edgeY=0;
                resize=edgeX!=0||edgeY!=0;
            }
            if(!resize&&!(editContent&&selected!=null&&rect(selected).contains(downX,downY))){JSONObject previous=selected;selected=null;for(int i=boxes().length()-1;i>=0;i--){JSONObject b=boxes().optJSONObject(i);if(rect(b).contains(downX,downY)){selected=b;break;}}if(previous!=selected){layerIndex=0;editContent=false;}}
            if(selected==null){outside.run();changed();return true;}
            before=state.toString();
            dragContent=editContent&&contentTarget()!=null;dragLayer=dragContent?contentTarget():selected;
            RectF bounds=rect(selected);dragUnitW=dragContent?bounds.width():getWidth();dragUnitH=dragContent?bounds.height():getHeight();
            x0=(float)dragLayer.optDouble("x",0);y0=(float)dragLayer.optDouble("y",0);w0=(float)dragLayer.optDouble("w",100);h0=(float)dragLayer.optDouble("h",100);
            drag=true;changed();return true;
        }
        if(pressedControl>=0){
            if(action==MotionEvent.ACTION_CANCEL){stopFine();pressedControl=-1;pointer=-1;return true;}
            if(action==MotionEvent.ACTION_MOVE&&pressedControl>=4&&hitControl(e.getX(),e.getY())!=pressedControl){stopFine();pressedControl=-1;return true;}
            if(action==MotionEvent.ACTION_UP){int hit=pressedControl;boolean repeated=fineRepeating;stopFine();pressedControl=-1;pointer=-1;if(hit==hitControl(e.getX(),e.getY())){if(hit>=4){if(!repeated)fineStep(hit-4);}else if(containerControls!=null)containerControls.open(hit);}return true;}
            return true;
        }
        if(action==MotionEvent.ACTION_POINTER_DOWN&&preview){pointer=-1;return true;}
        if(action==MotionEvent.ACTION_MOVE&&drag&&selected!=null){
            int i=e.findPointerIndex(pointer);if(i<0)return true;float dx=e.getX(i)-downX,dy=e.getY(i)-downY;if(!moved&&Math.hypot(dx,dy)<dp(3))return true;
            JSONObject target=dragLayer==null?selected:dragLayer;
            if(!moved&&resize){if(dragContent)rememberRenderRatio(target,requestedLayerRect(rect(selected),target));else rememberContainerRatios(selected);}
            moved=true;dx=dx*100/(dragLayer==null?getWidth():Math.max(1,dragUnitW));dy=dy*100/(dragLayer==null?getHeight():Math.max(1,dragUnitH));
            float minimum=dragContent?3:2;
            if(resize&&dragContent){
                float left=edgeX<0?clamp(x0+dx,x0+w0-100,x0+w0-minimum):x0,right=edgeX>0?clamp(x0+w0+dx,x0+minimum,x0+100):x0+w0;
                float top=edgeY<0?clamp(y0+dy,y0+h0-100,y0+h0-minimum):y0,bottom=edgeY>0?clamp(y0+h0+dy,y0+minimum,y0+100):y0+h0;
                float nw=right-left,nh=bottom-top;set(target,"x",V11ContentPosition.clamp(left,nw));set(target,"y",V11ContentPosition.clamp(top,nh));set(target,"w",nw);set(target,"h",nh);
            }else if(resize){float left=edgeX<0?clamp(x0+dx,0,x0+w0-minimum):x0,right=edgeX>0?clamp(x0+w0+dx,x0+minimum,100):x0+w0;float top=edgeY<0?clamp(y0+dy,0,y0+h0-minimum):y0,bottom=edgeY>0?clamp(y0+h0+dy,y0+minimum,100):y0+h0;set(target,"x",left);set(target,"y",top);set(target,"w",right-left);set(target,"h",bottom-top);}
            else if(dragContent){set(target,"x",V11ContentPosition.clamp(x0+dx,w0));set(target,"y",V11ContentPosition.clamp(y0+dy,h0));}
            else{set(target,"x",clamp(x0+dx,0,100-w0));set(target,"y",clamp(y0+dy,0,100-h0));}
            changed();return true;
        }
        if(action==MotionEvent.ACTION_CANCEL){if(drag&&moved){state=parse(before);deselect();}drag=false;pointer=-1;return true;}
        if(action==MotionEvent.ACTION_UP||(action==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(e.getActionIndex())==pointer)){
            if(preview&&action==MotionEvent.ACTION_UP){
                if(pointer<0){return true;}
                float dx=e.getX()-downX,dy=e.getY()-downY;
                if(favoriteSwipe!=null){
                    boolean horizontal=favoriteHorizontal(favoriteSwipe);float primary=horizontal?dx:dy,secondary=horizontal?dy:dx;
                    if(Math.abs(primary)>dp(30)&&Math.abs(primary)>Math.abs(secondary))scrollFavorites(favoriteSwipe,primary<0?1:-1);
                    else if(Math.hypot(dx,dy)<dp(12))runAt(e.getX(),e.getY());
                    favoriteSwipe=null;
                }else if(Math.abs(dx)>dp(55)&&Math.abs(dx)>Math.abs(dy))goPage(pageIndex()+(dx<0?1:-1));
                else if(Math.hypot(dx,dy)<dp(12))runAt(e.getX(),e.getY());
                pointer=-1;return true;
            }
            if(drag&&moved)remember(before);else if(drag&&selected!=null&&!moved&&selected.optJSONObject("smart")!=null&&selected.optJSONObject("smart").optBoolean("interactive")&&action==MotionEvent.ACTION_UP){actions.run(selected.optJSONObject("smart"));}else if(selected==null&&action==MotionEvent.ACTION_UP){float dx=e.getX()-downX,dy=e.getY()-downY;if(Math.abs(dx)>dp(55)&&Math.abs(dx)>Math.abs(dy))goPage(pageIndex()+(dx<0?1:-1));}
            drag=false;pointer=-1;changed();return true;
        }return true;
    }

    // V11 structure: box -> groups -> active group -> ordered layers.
    private JSONObject makeLayer(String kind){
        JSONObject l=new JSONObject();set(l,"kind",kind);set(l,"name",kind.equals("text")?"Text liber":kind.equals("diamond")?"Diamond":"Container standard");set(l,"text",kind.equals("text")?"DJ88 BID":"");set(l,"x",0);set(l,"y",0);set(l,"w",100);set(l,"h",100);set(l,"font",30);set(l,"opacity",1);set(l,"fontFamily","sans-serif");return l;
    }
    private JSONObject makeGroup(JSONObject l){JSONObject g=new JSONObject();set(g,"name","Grup");set(g,"event","none");JSONArray layers=new JSONArray();if(l!=null)layers.put(l);set(g,"layers",layers);return g;}
    private JSONArray groups(JSONObject b){
        JSONArray g=b.optJSONArray("groups");if(g!=null&&g.length()>0)return g;
        JSONObject l=makeLayer(b.optString("kind","container"));
        for(String k:new String[]{"text","preset","glass","rim","variant"})if(b.has(k))set(l,k,b.opt(k));
        g=new JSONArray().put(makeGroup(l));set(b,"groups",g);set(b,"active",0);return g;
    }
    private JSONObject activeGroup(JSONObject b){JSONArray g=groups(b);int i=Math.max(0,Math.min(b.optInt("active"),g.length()-1));return g.optJSONObject(i);}
    private JSONArray activeLayers(JSONObject b){
        if(preview){JSONArray g=groups(b);JSONObject fallback=null;for(int i=0;i<g.length();i++){JSONObject item=g.optJSONObject(i);String ev=item.optString("event","none");if(!ev.equals("none")&&eventMatches(ev))return item.optJSONArray("layers");if(ev.equals("none")&&(fallback==null||item==activeGroup(b)))fallback=item;}return fallback==null?new JSONArray():fallback.optJSONArray("layers");}
        return activeGroup(b).optJSONArray("layers");
    }
    private JSONObject layer(){if(selected==null)return null;return activeLayers(selected).optJSONObject(layerIndex);}
    private RectF requestedLayerRect(RectF r,JSONObject l){
        float x=(float)l.optDouble("x",0),y=(float)l.optDouble("y",0),w=(float)l.optDouble("w",100),h=(float)l.optDouble("h",100);
        return new RectF(r.left+r.width()*x/100,r.top+r.height()*y/100,r.left+r.width()*(x+w)/100,r.top+r.height()*(y+h)/100);
    }
    RectF layerRect(RectF r,JSONObject l){
        double x=l.optDouble("x",0),y=l.optDouble("y",0),w=l.optDouble("w",100),h=l.optDouble("h",100);
        return new RectF(r.left+r.width()*(float)V11ContentPosition.fitStart(x,w)/100,
            r.top+r.height()*(float)V11ContentPosition.fitStart(y,h)/100,
            r.left+r.width()*(float)V11ContentPosition.fitEnd(x,w)/100,
            r.top+r.height()*(float)V11ContentPosition.fitEnd(y,h)/100);
    }
    public int groupCount(){return selected==null?0:groups(selected).length();}
    public int activeGroupIndex(){return selected==null?0:selected.optInt("active");}
    public String groupName(int i){return groups(selected).optJSONObject(i).optString("name","Grup");}
    public int layerCount(){return selected==null?0:activeLayers(selected).length();}
    public int activeLayerIndex(){return layerIndex;}
    public String layerName(int i){return activeLayers(selected).optJSONObject(i).optString("name");}
    public String layerKind(){JSONObject l=layer();return l==null?"":l.optString("kind");}
    public void chooseGroup(int i){if(i>=0&&i<groupCount()){set(selected,"active",i);layerIndex=0;changed();}}
    public void chooseLayer(int i){if(i>=0&&i<layerCount()){layerIndex=i;changed();}}
    public void addGroup(){if(selected==null||groupCount()>=30)return;snapshot();groups(selected).put(makeGroup(makeLayer("text")));chooseGroup(groupCount()-1);}
    public void addLayer(String kind){if(selected==null||layerCount()>=100)return;snapshot();activeLayers(selected).put(makeLayer(kind));chooseLayer(layerCount()-1);}
    public void replaceLayer(String kind){if(layer()==null)return;snapshot();try{activeLayers(selected).put(layerIndex,makeLayer(kind));}catch(JSONException e){throw new IllegalStateException(e);}changed();}
    public void removeLayer(){if(layer()==null)return;snapshot();activeLayers(selected).remove(layerIndex);layerIndex=Math.max(0,layerCount()-1);changed();}
    public void removeGroup(){if(selected==null)return;if(groupCount()<=1)return;snapshot();groups(selected).remove(activeGroupIndex());chooseGroup(Math.min(activeGroupIndex(),groupCount()-1));}
    private void swap(JSONArray ar,int i,int j){try{Object x=ar.get(i);ar.put(i,ar.get(j));ar.put(j,x);}catch(JSONException e){throw new IllegalStateException(e);}}
    public void reorderLayer(int delta){int j=layerIndex+delta;if(layer()==null||j<0||j>=layerCount())return;snapshot();swap(activeLayers(selected),layerIndex,j);chooseLayer(j);}
    public void reorderGroup(int delta){int i=activeGroupIndex(),j=i+delta;if(j<0||j>=groupCount())return;snapshot();swap(groups(selected),i,j);chooseGroup(j);}
    public void renameGroup(String name){if(selected==null)return;snapshot();set(activeGroup(selected),"name",name);changed();}
    public String layerString(String k,String fallback){JSONObject l=layer();return l==null?fallback:l.optString(k,fallback);}
    public double layerNumber(String k,double fallback){JSONObject l=layer();return l==null?fallback:l.optDouble(k,fallback);}
    public void setLayerString(String k,String value){if(layer()==null)return;snapshot();set(layer(),k,value);changed();}
    public void setLayerNumber(String k,double value){JSONObject l=layer();if(l==null||Double.isNaN(value)||Double.isInfinite(value))return;snapshot();
        if(k.equals("w")||k.equals("h"))rememberRenderRatio(l,requestedLayerRect(rect(selected),l));
        if(k.equals("x"))value=V11ContentPosition.clamp(value,l.optDouble("w",100));
        if(k.equals("y"))value=V11ContentPosition.clamp(value,l.optDouble("h",100));
        if(k.equals("w")||k.equals("h"))value=Math.max(3,Math.min(100,value));
        if(k.equals("opacity"))value=Math.max(0,Math.min(1,value));
        if(k.equals("font"))value=Math.max(8,Math.min(100,value));
        set(l,k,value);if(k.equals("w"))set(l,"x",V11ContentPosition.clamp(l.optDouble("x",0),value));if(k.equals("h"))set(l,"y",V11ContentPosition.clamp(l.optDouble("y",0),value));changed();
    }

    private JSONObject palette(){
        JSONObject colors=state.optJSONObject("palette");
        if(colors==null){colors=new JSONObject();String[] keys={"wall","widget","text","accent"};int[] values={0xff171010,0xff201717,0xfffff3e8,0xffcb9d80};int[] alpha={0,80,100,100};for(int i=0;i<keys.length;i++){JSONObject item=new JSONObject();set(item,"rgb",values[i]);set(item,"alpha",alpha[i]);set(item,"light",100);set(colors,keys[i],item);}set(state,"palette",colors);}return colors;
    }
    private JSONObject colorItem(String key){JSONObject colors=palette(),item=colors.optJSONObject(key);if(item!=null)return item;int rgb=key.equals("wall")?0xff171010:key.equals("widget")?0xff201717:key.equals("accent")?0xffcb9d80:0xfffff3e8;item=new JSONObject();set(item,"rgb",rgb);set(item,"alpha",key.equals("wall")?0:key.equals("widget")?80:100);set(item,"light",100);set(colors,key,item);return item;}
    public int colorValue(String key,String field){JSONObject item=colorItem(key);if(item==null)return 0;if(field.equals("hue")){float[] hsv=new float[3];Color.colorToHSV(item.optInt("rgb"),hsv);return Math.round((360-hsv[0])%360);}return item.optInt(field,100);}
    public void setColorValue(String key,String field,int value){JSONObject item=colorItem(key);if(item==null)return;if(field.equals("hue"))set(item,"rgb",Color.HSVToColor(new float[]{(360-value)%360,1,1}));else if(field.equals("alpha")||field.equals("light"))set(item,field,Math.max(0,Math.min(100,value)));changed();}
    public int resolvedColor(String key){JSONObject item=colorItem(key);int rgb=item.optInt("rgb");float f=Math.max(0,Math.min(100,item.optInt("light",100)))/100f;return Color.argb(Math.round(Math.max(0,Math.min(100,item.optInt("alpha",100)))*2.55f),Math.round(Color.red(rgb)*f),Math.round(Color.green(rgb)*f),Math.round(Color.blue(rgb)*f));}
    public void selectWallpaper(String key){snapshot();set(current(),"wallpaper",key);changed();}
    public double boxNumber(String k,double fallback){return selected==null?fallback:selected.optDouble(k,fallback);}
    public int boxColor(){return selected==null?resolvedColor("widget"):selected.optInt("boxColor",resolvedColor("widget"));}
    public void setBoxColor(int color){if(selected==null)return;snapshot();set(selected,"boxColor",color);changed();}
    public void resetBoxColor(){if(selected==null)return;snapshot();selected.remove("boxColor");changed();}
    public boolean setBoxNumber(String k,double value){
        if(selected==null||!Double.isFinite(value))return false;
        double limit;
        switch(k){
            case "x":limit=100-selected.optDouble("w",25);value=Math.max(0,Math.min(limit,value));break;
            case "y":limit=100-selected.optDouble("h",25);value=Math.max(0,Math.min(limit,value));break;
            case "w":limit=100-selected.optDouble("x",0);value=Math.max(2,Math.min(limit,value));break;
            case "h":limit=100-selected.optDouble("y",0);value=Math.max(2,Math.min(limit,value));break;
            case "opacity":value=Math.max(0,Math.min(1,value));break;
            default:return false;
        }
        snapshot();if(k.equals("w")||k.equals("h"))rememberContainerRatios(selected);set(selected,k,value);changed();return true;
    }
    public void setBoxStyle(String style){if(selected==null)return;snapshot();selected.remove("bidShape");set(selected,"style",style);changed();}
    private Bitmap facadeForToolbar;
    private final NativeV11Backdrop backdrop=new NativeV11Backdrop();
    private void drawBackground(Canvas canvas){
        String key=current().optString("wallpaper","official");
        RectF full=new RectF(0,0,getWidth(),getHeight());
        int tint=resolvedColor("wall");backdrop.set(key.equals("official")?art.facade():null,full,tint);
        if(!key.equals("official")){
            p.setStyle(Paint.Style.FILL);p.setColor(Color.BLACK);canvas.drawRect(full,p);
            boolean animated=key.startsWith("CLP11/")&&animations.draw(canvas,full,key.substring(6),"cover");
            Bitmap bmp=animated?null:key.startsWith("import:")?images.load(key.substring(7)):art.original(key,false);
            if(bmp!=null){RectF dst=NativeV11Images.fit(full,bmp.getWidth(),bmp.getHeight(),"cover");p.setColor(Color.WHITE);p.setFilterBitmap(true);canvas.drawBitmap(bmp,null,dst,p);
                if(!key.equals("CLP11/livefrog")&&!key.equals("CLP11/livesnow")&&!key.equals("solid")&&!key.equals("black"))backdrop.set(bmp,dst,tint);
            }
            if(key.equals("solid")){p.setColor(resolvedColor("wall")|0xff000000);canvas.drawRect(full,p);}
        }
        if(!key.equals("solid")&&!key.equals("black")){p.setColor(resolvedColor("wall"));canvas.drawRect(full,p);}
        // The V11 official artwork contains the original top toolbar. Retain its strip
        // over alternate wallpapers; layout is provisional until screenshot validation.
        if(!key.equals("official")||Color.alpha(resolvedColor("wall"))>0){
            if(facadeForToolbar==null)facadeForToolbar=art.facade();
            if(facadeForToolbar!=null){int top=Math.round(facadeForToolbar.getHeight()*.14f);p.setColor(Color.WHITE);canvas.drawBitmap(facadeForToolbar,new Rect(0,0,facadeForToolbar.getWidth(),top),new RectF(0,0,full.width(),full.height()*.14f),p);}
        }
    }

    private final NativeV11VehicleState vehicleState=new NativeV11VehicleState();
    // Only an authenticated, verified local OEM adapter may call this entry point.
    void observeVehicleState(int knownMask,int openMask){vehicleState.observe(knownMask,openMask,android.os.SystemClock.elapsedRealtime());postInvalidate();}
    void clearVehicleState(){vehicleState.clear();postInvalidate();}
    private boolean eventMatches(String event){
        if(event.equals("none"))return true;
        if(NativeV11VehicleState.isEvent(event))return vehicleState.matches(event,android.os.SystemClock.elapsedRealtime());
        int mode=getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        if(event.equals("night"))return mode==android.content.res.Configuration.UI_MODE_NIGHT_YES;
        if(event.equals("day"))return mode==android.content.res.Configuration.UI_MODE_NIGHT_NO;
        if(event.equals("move"))return instruments.moving();
        if(event.equals("stop"))return instruments.stationary();
        if(event.equals("song"))return instruments.songChanged();
        if(event.equals("weather"))return instruments.weatherChanged();
        if(event.equals("notification"))return V11MediaAccessService.eventActive();
        // Never assume a vehicle is stationary when no verified sensor is connected.
        return false;
    }
    public String groupEvent(){return selected==null?"none":activeGroup(selected).optString("event","none");}
    public void setGroupEvent(String event){if(selected==null)return;snapshot();set(activeGroup(selected),"event",event);changed();}
    public JSONObject smart(){return selected==null?null:selected.optJSONObject("smart");}
    public float smartOpacity(JSONObject config){
        if(config!=null)for(int n=0;n<boxes().length();n++){
            JSONObject b=boxes().optJSONObject(n);
            if(b!=null&&b.optJSONObject("smart")==config)return (float)Math.max(0,Math.min(1,b.optDouble("opacity",1)));
        }
        return 0f;
    }
    public RectF smartContainerBounds(JSONObject config){if(config==null)return null;for(int n=0;n<boxes().length();n++){JSONObject b=boxes().optJSONObject(n);if(b!=null&&b.optJSONObject("smart")==config&&b.optDouble("opacity",1)>0&&(preview||config.optBoolean("interactive")))return rect(b);}return null;}
    public RectF smartBounds(JSONObject config){RectF outer=smartContainerBounds(config);return outer==null?null:layerRect(outer,config);}
    public void assignSmart(String kind,String label,String target,boolean existing){
        if(existing&&selected==null)return;
        if(!existing&&boxes().length()>=150)return;
        snapshot();
        if(!existing){JSONObject b=new JSONObject();set(b,"kind","container");set(b,"x",20);set(b,"y",20);set(b,"w",60);set(b,"h",60);set(b,"style","none");boxes().put(b);selected=b;layerIndex=0;}
        JSONObject config=new JSONObject();set(config,"kind",kind);set(config,"label",label);set(config,"target",target);set(config,"interactive",false);set(selected,"smart",config);preview=false;changed();
    }
    public void toggleSmart(){JSONObject s=smart();if(s==null)return;snapshot();set(s,"interactive",!s.optBoolean("interactive"));changed();}
    public void clearSmart(){if(smart()==null)return;snapshot();selected.remove("smart");changed();}
    public boolean appShowName(){JSONObject l=layer();return l==null||l.optBoolean("appShowName",true);}
    public void toggleAppName(){JSONObject l=layer();if(l==null)return;snapshot();set(l,"appShowName",!appShowName());changed();}
    public void clearApp(){JSONObject l=layer();if(l==null)return;snapshot();set(l,"action","Empty");l.remove("target");l.remove("actionLabel");l.remove("imageKey");l.remove("iconSample");l.remove("designAsset");changed();}
    public void assignAction(String action,String target,String label){if(layer()==null)return;snapshot();set(layer(),"action",action);set(layer(),"target",target);set(layer(),"actionLabel",label);changed();}
    private void runAt(float x,float y){
        for(int i=boxes().length()-1;i>=0;i--){JSONObject b=boxes().optJSONObject(i);RectF r=rect(b);if(b.optDouble("opacity",1)<=0||!r.contains(x,y))continue;
            JSONObject smart=b.optJSONObject("smart");if(smart!=null&&layerRect(r,smart).contains(x,y)){actions.run(smart);return;}
            JSONArray layers=activeLayers(b);for(int j=layers.length()-1;j>=0;j--){
                JSONObject l=layers.optJSONObject(j);if(l==null||l.optDouble("opacity",1)<=0||!eventMatches(l.optString("show","none")))continue;
                RectF hit=layerRect(r,l);if(!hit.contains(x,y))continue;
                if(isFavorite(l)){JSONArray list=visibleFavorites(l);if(list!=null){int start=favoriteStart(l,list.length()),end=Math.min(list.length(),start+favoriteCapacity(l));for(int f=start;f<end;f++){JSONObject app=list.optJSONObject(f);if(app!=null&&favoriteCell(hit,l,f-start).contains(x,y)){actions.run(app);return;}}}return;}
                if(!l.optString("action","Empty").equals("Empty")){actions.run(l);return;}
                String id=l.optString("kind");if(NativeV11Instruments.clickable(id)){
                    JSONObject request=new JSONObject();set(request,"action","V11Widget");set(request,"kind",id);set(request,"fraction",Math.max(0,Math.min(1,(x-hit.left)/Math.max(1,hit.width()))));actions.run(request);return;
                }
            }
        }
    }

    public static boolean decorative(String kind){return java.util.Arrays.asList("shape","hline","vline","animation","o_animation","decor","image").contains(kind);}
    private void drawDecoration(Canvas canvas,RectF r,JSONObject l){
        String kind=l.optString("kind");if(!decorative(kind))return;
        Paint paint=decorationPaint;paint.setColor(l.optInt("color",resolvedColor("accent")));
        if(kind.equals("image"))return;
        if(kind.equals("decor")){float radius=Math.min(r.width(),r.height())*.42f;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,radius*.035f));canvas.drawCircle(r.centerX(),r.centerY(),radius,paint);canvas.drawCircle(r.centerX(),r.centerY(),radius*.78f,paint);paint.setStyle(Paint.Style.FILL);return;}
        if(kind.equals("shape")){RectF inner=new RectF(r);inner.inset(r.width()*.05f,r.height()*.05f);canvas.drawRoundRect(inner,inner.width()*.09f,inner.height()*.09f,paint);}
        else if(kind.equals("hline")||kind.equals("vline")){paint.setColor(l.optInt("color",resolvedColor("text")));float thick=dp(2)/2;if(kind.equals("hline"))canvas.drawRect(r.left+r.width()*.025f,r.centerY()-thick,r.right-r.width()*.025f,r.centerY()+thick,paint);else canvas.drawRect(r.centerX()-thick,r.top+r.height()*.025f,r.centerX()+thick,r.bottom-r.height()*.025f,paint);}
        else { // Decorative animation, not audio telemetry.
            String mode=l.optString("animationMode","static");
            if(mode.equals("frog")){if(animations.draw(canvas,r,"designfrog_anim","contain"))return;Bitmap frog=art.original("CLP11/design_frog",false);if(frog!=null){assetPaint.setAlpha(255);canvas.drawBitmap(frog,null,NativeV11Images.fit(r,frog.getWidth(),frog.getHeight(),"contain"),assetPaint);}return;}
            int count=Math.max(4,Math.min(40,l.optInt("animationBars",20)));
            double speed=Math.max(.25,Math.min(4,l.optDouble("animationSpeed",1))),amplitude=Math.max(0,Math.min(100,l.optDouble("animationAmplitude",70)))/100;
            boolean moving=animationRunning&&!mode.equals("static");
            double phase=moving?android.os.SystemClock.uptimeMillis()/1000.0*speed*2*Math.PI:0;
            float w=r.width()*.9f/count,base=r.top+r.height()*.875f;int v=l.optInt("variant");
            for(int j=0;j<count;j++){
                double level=(15+((j*37+v*13)%85))/100.0;
                if(moving){double wave=mode.equals("pulse")?Math.sin(phase):Math.sin(phase+j*.6);level=Math.max(.08,Math.min(1,level*(1-amplitude*.5)+amplitude*.5*(1+wave)));}
                float x=r.left+r.width()*.05f+j*w,h=(float)(r.height()*.75*level);
                canvas.drawRoundRect(new RectF(x,base-h,x+Math.max(1,w-dp(3)),base),dp(2),dp(2),paint);
            }
            if(moving)postInvalidateDelayed(33);
        }
    }
    public JSONObject shapeDraft(){
        JSONObject s=selected==null?null:selected.optJSONObject("bidShape");
        if(s!=null)return parse(s.toString());
        s=NativeV11Shape.defaults();
        if(selected!=null){String style=selected.optString("style","none");set(s,"preset",style.equals("round")?"round":style.equals("soft")?"soft":"rect");set(s,"fill",style.equals("none")?"transparent":"solid");set(s,"color",String.format(java.util.Locale.ROOT,"#%06x",boxColor()&0xffffff));set(s,"alpha",Math.round(Color.alpha(boxColor())*100f/255));}
        return s;
    }
    public void applyShape(JSONObject s,boolean create){
        if(!create&&selected==null)return;if(create&&boxes().length()>=150)return;
        snapshot();
        if(create){JSONObject b=new JSONObject();set(b,"kind","container");set(b,"x",37.5);set(b,"y",37.5);set(b,"w",25);set(b,"h",25);boxes().put(b);selected=b;layerIndex=0;}
        set(selected,"bidShape",parse(s.toString()));preview=false;changed();
    }
    public int individualColor(){JSONObject l=layer();return l==null?resolvedColor("text"):l.optInt("color",resolvedColor("text"));}
    public void setIndividualColor(int color){if(layer()==null)return;snapshot();set(layer(),"color",color);changed();}

    NativeV11Images imageStore(){return images;}
    public void assignLayerImage(String key){JSONObject l=layer();if(l==null)return;snapshot();set(l,"imageKey",key);changed();}
    public void clearLayerImage(){JSONObject l=layer();if(l==null||!l.has("imageKey"))return;snapshot();l.remove("imageKey");changed();}
    public void addDiamondLayer(String key,String label,boolean replace){
        if(selected==null||(!replace&&layerCount()>=100)||(replace&&layer()==null))return;
        snapshot();JSONObject old=layer(),next=makeLayer("diamond");set(next,"name","Diamond "+label);set(next,"preset",key);set(next,"glass",72);set(next,"rim",100);
        if(replace){for(String field:new String[]{"x","y","w","h","opacity","show","action","target","label"})if(old.has(field))set(next,field,old.opt(field));
            if("diamond".equals(old.optString("kind"))){set(next,"glass",old.optInt("glass",72));set(next,"rim",old.optInt("rim",100));}
            try{activeLayers(selected).put(layerIndex,next);}catch(JSONException e){throw new IllegalStateException(e);}}
        else{activeLayers(selected).put(next);layerIndex=layerCount()-1;}changed();
    }

    private boolean animationRunning;
    void animationsActive(boolean active){animationRunning=active;animations.active(active);if(active)invalidate();}
    @Override protected boolean verifyDrawable(android.graphics.drawable.Drawable who){return animations!=null&&animations.owns(who)||super.verifyDrawable(who);}
    private boolean drawOriginalDesign(Canvas canvas,RectF r,String key){
        if(key.isEmpty())return false;
        if(animations.draw(canvas,r,key,"contain"))return true;
        Bitmap bmp=art.original("CLP11/"+key,false);
        if(bmp==null)return false;
        Paint paint=assetPaint;
        canvas.drawBitmap(bmp,null,NativeV11Images.fit(r,bmp.getWidth(),bmp.getHeight(),"contain"),paint);return true;
    }
    public void addOriginalDesign(String key,String label){
        if(boxes().length()>=150)return;snapshot();JSONObject b=new JSONObject();set(b,"kind","container");set(b,"x",35);set(b,"y",35);set(b,"w",25);set(b,"h",25);
        JSONObject l=makeLayer("container");set(l,"name",label);set(l,"designAsset",key);set(b,"groups",new JSONArray().put(makeGroup(l)));set(b,"active",0);
        boxes().put(b);selected=b;layerIndex=0;preview=false;changed();
    }

    private static boolean isFavorite(JSONObject l){String k=l.optString("kind");return k.equals("o_favorite")||k.equals("o_favorite_h");}
    public JSONArray favoriteApps(){JSONObject l=layer();JSONArray list=l==null?null:l.optJSONArray("favorites");return list==null?new JSONArray():parse("{\"list\":"+list.toString()+"}").optJSONArray("list");}
    public boolean addFavorite(String target,String label){JSONObject l=layer();if(l==null||!isFavorite(l))return false;JSONArray list=l.optJSONArray("favorites");if(list==null)list=new JSONArray();if(list.length()>=30)return false;for(int n=0;n<list.length();n++){JSONObject item=list.optJSONObject(n);if(item!=null&&target.equals(item.optString("target")))return false;}snapshot();JSONObject item=new JSONObject();set(item,"action","Your application");set(item,"target",target);set(item,"actionLabel",label);JSONArray folders=favoriteFolders();String active=l.optString("activeFolder",folders.optString(0,"folder1"));set(item,"folders",new JSONArray().put(active.isEmpty()?folders.optString(0,"folder1"):active));list.put(item);set(l,"favorites",list);changed();return true;}
    public void removeFavorite(int n){JSONObject l=layer();if(l==null||!isFavorite(l))return;JSONArray list=l.optJSONArray("favorites");if(list==null||n<0||n>=list.length())return;snapshot();list.remove(n);changed();}
    public void renameFavorite(int n,String label){JSONObject l=layer();JSONArray list=l==null?null:l.optJSONArray("favorites");JSONObject item=list==null?null:list.optJSONObject(n);if(item==null||label.trim().isEmpty())return;snapshot();set(item,"actionLabel",label.trim());changed();}
    public void moveFavorite(int n,int delta){JSONObject l=layer();JSONArray list=l==null?null:l.optJSONArray("favorites");int j=n+delta;if(list==null||n<0||n>=list.length()||j<0||j>=list.length())return;snapshot();swap(list,n,j);changed();}
    public JSONArray favoriteFolders(){JSONObject l=layer();JSONArray folders=l==null?null:l.optJSONArray("folders");return folders==null?new JSONArray().put("folder1"):parse("{\"list\":"+folders.toString()+"}").optJSONArray("list");}
    private boolean hasFolder(JSONArray folders,String name){if(folders!=null)for(int i=0;i<folders.length();i++)if(name.equals(folders.optString(i)))return true;return false;}
    private JSONArray visibleFavorites(JSONObject l){JSONArray list=l.optJSONArray("favorites");if(list==null)return null;String active=l.optString("activeFolder");if(active.isEmpty())return list;JSONArray filtered=new JSONArray();for(int i=0;i<list.length();i++){JSONObject item=list.optJSONObject(i);if(item!=null&&(item.has("folders")?hasFolder(item.optJSONArray("folders"),active):active.equals("folder1")))filtered.put(item);}return filtered;}
    private JSONObject favoriteItem(int i){JSONObject l=layer();JSONArray list=l==null?null:l.optJSONArray("favorites");return list==null?null:list.optJSONObject(i);}
    public boolean addFavoriteFolder(String name){JSONObject l=layer();name=name.trim();if(l==null||!isFavorite(l)||name.isEmpty()||name.length()>80)return false;JSONArray folders=favoriteFolders();if(folders.length()>=30||hasFolder(folders,name))return false;snapshot();folders.put(name);set(l,"folders",folders);changed();return true;}
    public boolean inFavoriteFolder(int i,String name){JSONObject item=favoriteItem(i);return item!=null&&(item.has("folders")?hasFolder(item.optJSONArray("folders"),name):name.equals("folder1"));}
    public void toggleFavoriteFolder(int i,String name){JSONObject item=favoriteItem(i);if(item==null||!hasFolder(favoriteFolders(),name))return;snapshot();JSONArray folders=item.optJSONArray("folders");if(folders==null)folders=new JSONArray().put("folder1");boolean found=false;for(int j=folders.length()-1;j>=0;j--)if(name.equals(folders.optString(j))){folders.remove(j);found=true;}if(!found)folders.put(name);set(item,"folders",folders);changed();}
    public void deleteFavoriteFolder(String name){JSONObject l=layer();JSONArray folders=favoriteFolders();if(l==null||folders.length()<=1||!hasFolder(folders,name))return;snapshot();for(int j=folders.length()-1;j>=0;j--)if(name.equals(folders.optString(j)))folders.remove(j);set(l,"folders",folders);JSONArray list=l.optJSONArray("favorites");if(list!=null)for(int i=0;i<list.length();i++){JSONObject item=list.optJSONObject(i);if(item==null)continue;JSONArray member=item.optJSONArray("folders");if(member==null)member=new JSONArray().put("folder1");for(int j=member.length()-1;j>=0;j--)if(name.equals(member.optString(j)))member.remove(j);set(item,"folders",member);}if(name.equals(l.optString("activeFolder")))set(l,"activeFolder","");favoritePages.remove(l);changed();}
    public void selectFavoriteFolder(String name){JSONObject l=layer();if(l==null||(!name.isEmpty()&&!hasFolder(favoriteFolders(),name)))return;snapshot();set(l,"activeFolder",name);favoritePages.remove(l);changed();}
    private JSONObject iconOwner(int i){return i<0?layer():favoriteItem(i);}
    public void setFavoriteIcon(int i,String key){JSONObject item=iconOwner(i);if(item==null)return;snapshot();item.remove("iconSample");if(key.isEmpty())item.remove("imageKey");else set(item,"imageKey",key);changed();}
    public void chooseIconSample(int i,int sample){JSONObject item=iconOwner(i);if(item==null||sample<0||sample>=19)return;snapshot();item.remove("imageKey");set(item,"iconSample",sample);changed();}
    public boolean autoCorrectIcon(){JSONObject l=layer();return l==null||l.optBoolean("autoIcon",true);}
    public void toggleAutoCorrectIcon(){JSONObject l=layer();if(l==null)return;snapshot();set(l,"autoIcon",!autoCorrectIcon());changed();}
    public double iconNumber(int i,String key){JSONObject item=iconOwner(i);JSONObject q=item==null?null:item.optJSONObject("iconGeometry");double def=key.equals("w")||key.equals("h")?90:5;return q==null?def:q.optDouble(key,def);}
    public void setIconGeometry(int i,double x,double y,double w,double h){JSONObject item=iconOwner(i);if(item==null||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(w)||!Double.isFinite(h))return;snapshot();w=Math.max(3,Math.min(100,w));h=Math.max(3,Math.min(100,h));JSONObject q=new JSONObject();set(q,"x",Math.max(0,Math.min(100-w,x)));set(q,"y",Math.max(0,Math.min(100-h,y)));set(q,"w",w);set(q,"h",h);set(item,"iconGeometry",q);changed();}
    Bitmap sampleIcon(int n){return n>=0&&n<19?iconCache.asset(getContext(),"favorite-icons/"+n+".webp"):null;}
    private final NativeV11TextureCache iconCache;
    private void drawAppIcon(Canvas c,RectF cell,JSONObject item,JSONObject layer,boolean showName){
        RectF slot=new RectF(cell.left,cell.top,cell.right,showName?cell.top+cell.height()*.70f:cell.bottom);
        JSONObject q=item.optJSONObject("iconGeometry");
        if(q!=null){double w=Math.max(3,Math.min(100,q.optDouble("w",90))),h=Math.max(3,Math.min(100,q.optDouble("h",90))),x=Math.max(0,Math.min(100-w,q.optDouble("x",5))),y=Math.max(0,Math.min(100-h,q.optDouble("y",5)));slot=new RectF(slot.left+(float)(slot.width()*x/100),slot.top+(float)(slot.height()*y/100),slot.left+(float)(slot.width()*(x+w)/100),slot.top+(float)(slot.height()*(y+h)/100));}
        boolean auto=layer.optBoolean("autoIcon",true);
        String fit=auto?"contain":"fill";
        Bitmap bitmap=images.load(item.optString("imageKey"));if(bitmap==null)bitmap=sampleIcon(item.optInt("iconSample",-1));
        if(bitmap!=null){assetPaint.setAlpha(255);c.drawBitmap(bitmap,null,NativeV11Images.fit(slot,bitmap.getWidth(),bitmap.getHeight(),fit),assetPaint);}
        else{
            android.graphics.drawable.Drawable drawable=instruments.appIcon(item.optString("target"));
            if(drawable==null){instruments.drawApp(c,cell,item.optString("target"),item.optString("actionLabel"),!showName,layer.optInt("color",resolvedColor("text")));return;}
            RectF dst=NativeV11Images.fit(slot,drawable.getIntrinsicWidth(),drawable.getIntrinsicHeight(),fit);
            drawable.setBounds(Math.round(dst.left),Math.round(dst.top),Math.round(dst.right),Math.round(dst.bottom));drawable.draw(c);
        }
        if(showName){Paint p=controlPaint;p.setStyle(Paint.Style.FILL);p.setColor(layer.optInt("color",resolvedColor("text")));p.setTypeface(Typeface.DEFAULT);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(6,cell.height()*.17f));String label=item.optString("actionLabel");while(p.measureText(label)>cell.width()*.96f&&p.getTextSize()>6)p.setTextSize(p.getTextSize()-1);c.drawText(label,cell.centerX(),cell.bottom-cell.height()*.12f,p);}
    }
    private RectF favoriteCell(RectF r,JSONObject l,int n){
        int cols=favoriteSetting(l,"cols",3,8),rows=favoriteSetting(l,"rows",2,8);
        int col=favoriteHorizontal(l)?n%cols:n/rows,row=favoriteHorizontal(l)?n/cols:n%rows;
        float w=r.width()/cols,h=r.height()/rows;
        return new RectF(r.left+col*w,r.top+row*h,r.left+(col+1)*w,r.top+(row+1)*h);
    }
    private void drawFavorites(Canvas c,RectF r,JSONObject l){
        JSONArray list=visibleFavorites(l);
        if(list==null||list.length()==0){instruments.draw(c,r,l.optString("kind"),theme(),l.optInt("variant"),resolvedColor("text"));return;}
        int start=favoriteStart(l,list.length()),end=Math.min(list.length(),start+favoriteCapacity(l));
        for(int n=start;n<end;n++){
            JSONObject item=list.optJSONObject(n);if(item==null)continue;RectF cell=favoriteCell(r,l,n-start);
            c.save();c.clipRect(cell);cell.inset(cell.width()*.04f,cell.height()*.04f);
            String bend=l.optString("bend","none");int cols=favoriteSetting(l,"cols",3,8),slot=n-start,col=favoriteHorizontal(l)?slot%cols:slot/favoriteSetting(l,"rows",2,8);
            float angle=bend.equals("none")?0:(float)((bend.equals("left")?-1:1)*Math.max(0,Math.min(60,l.optDouble("angle",0)))*(col/(double)Math.max(1,cols-1)-.5));
            c.rotate(angle,cell.centerX(),cell.centerY());
            drawAppIcon(c,cell,item,l,l.optBoolean("appShowName",true));
            c.restore();
        }
    }
}
