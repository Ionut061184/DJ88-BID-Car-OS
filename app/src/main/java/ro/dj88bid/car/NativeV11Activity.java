package ro.dj88bid.car;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Stage 1 of native parity. No WebView in this editor Activity. */
public final class NativeV11Activity extends Activity {
    private FrameLayout root;
    private ImageView artwork;
    private FrameLayout panel;
    private String edge="";
    private JSONObject catalog;
    private final Map<String,View> controls=new LinkedHashMap<>();
    private boolean full=true;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=new FrameLayout(this);
        root.setBackgroundColor(0xff080e15);
        artwork=new ImageView(this);
        artwork.setScaleType(ImageView.ScaleType.FIT_XY);
        try(InputStream in=getAssets().open("v11_native/facade.webp")){
            Bitmap bitmap=BitmapFactory.decodeStream(in);
            if(bitmap==null||bitmap.getWidth()!=2048||bitmap.getHeight()!=1152)throw new IOException("Unexpected artwork dimensions");
            artwork.setImageBitmap(bitmap);
        }catch(IOException e){Toast.makeText(this,"Fațada V11 indisponibilă",Toast.LENGTH_LONG).show();finish();return;}
        try(InputStream in=getAssets().open("v11_native/catalog.json")){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
            while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            catalog=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
        }catch(Exception e){Toast.makeText(this,"Catalogul V11 indisponibil",Toast.LENGTH_LONG).show();finish();return;}
        root.addView(artwork,new FrameLayout.LayoutParams(-1,-1));
        artwork.setOnClickListener(v->closePanel());
        hot("Undo",()->notice("Undo: încă neportat"),false);
        hot("Redo",()->notice("Redo: încă neportat"),false);
        hot("Salvare",()->notice("Salvarea temelor: încă neportată"),false);
        hot("Șterge",()->notice("Niciun container selectat"),false);
        hot("Meniu",()->toggle("top"),true);
        arrow("left","Catalog widgeturi");arrow("right","Straturi și proprietăți");arrow("bottom","Variante și pagini");
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{if(r-l!=orr-ol||b-t!=ob-ot)root.post(this::layoutControls);});
        setContentView(root);applyFullscreen();
    }
    private void notice(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    private void hot(String name,Runnable action,boolean enabled){
        View v=new View(this);v.setContentDescription(name);v.setFocusable(enabled);v.setEnabled(enabled);
        if(enabled)v.setOnClickListener(x->action.run());
        controls.put(name,v);root.addView(v,new FrameLayout.LayoutParams(1,1));
    }
    private void arrow(String name,String description){
        View v=new View(this){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                p.setColor(0xffeff4f7);p.setStrokeWidth(dp(1.25f));p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
                p.setShadowLayer(dp(1),0,dp(1),Color.BLACK);
                float x=getWidth()/2f,y=getHeight()/2f,d=dp(4),a=dp(6);
                boolean open=edge.equals(name);Path path=new Path();
                if(name.equals("bottom")){float s=open?1:-1;path.moveTo(x-a,y-s*d);path.lineTo(x,y+s*d);path.lineTo(x+a,y-s*d);}
                else{float s=(name.equals("left")?!open:open)?1:-1;path.moveTo(x-s*d,y-a);path.lineTo(x+s*d,y);path.lineTo(x-s*d,y+a);}
                c.drawPath(path,p);
            }
        };
        v.setContentDescription(description);v.setFocusable(true);v.setOnClickListener(x->toggle(name));controls.put(name,v);root.addView(v,new FrameLayout.LayoutParams(1,1));
    }
    private void place(View v,int x,int y,int w,int h){
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.max(1,w),Math.max(1,h));lp.leftMargin=x;lp.topMargin=y;v.setLayoutParams(lp);
    }
    private void layoutControls(){
        int w=root.getWidth(),h=root.getHeight();if(w==0||h==0)return;
        String[] names={"Undo","Redo","Salvare","Șterge","Meniu"};float[] x={.720f,.773f,.826f,.883f,.937f};float[] widths={.051f,.051f,.051f,.050f,.047f};
        for(int i=0;i<names.length;i++)place(controls.get(names[i]),Math.round(w*x[i]),Math.round(h*.02f),Math.round(w*widths[i]),Math.round(h*.11f));
        int a=dp(44);
        place(controls.get("left"),0,(h-a)/2,a,a);place(controls.get("right"),w-a,(h-a)/2,a,a);place(controls.get("bottom"),(w-a)/2,h-a,a,a);
        if(panel!=null)positionPanel();
    }
    private void applyFullscreen(){
        getWindow().getDecorView().setSystemUiVisibility(full?5894:0);
    }
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)applyFullscreen();}
    @Override public void onBackPressed(){if(panel!=null)closePanel();else super.onBackPressed();}
    private void closePanel(){if(panel!=null){root.removeView(panel);panel=null;}edge="";refreshArrows();}
    private void refreshArrows(){for(String n:new String[]{"left","right","bottom"})controls.get(n).invalidate();}
    private void toggle(String name){if(edge.equals(name)){closePanel();return;}closePanel();edge=name;
        if(name.equals("left"))showCategories();
        else if(name.equals("top"))showMainMenu();
        else {newPanel();addRow(name.equals("right")?"Straturi și proprietăți":"Variante și pagini",null);addRow("Portare nativă în curs — nicio funcție simulată",null);}
        refreshArrows();
    }
    private LinearLayout rows;
    private GradientDrawable glass(boolean button){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,button?new int[]{0xff263945,0xff0b1118,0xff14232e}:new int[]{0xea23313b,0xf5080e15,0xf5101b25});
        g.setCornerRadius(dp(button?9:16));g.setStroke(dp(button?1:2),button?0xff8e9ba2:0xffbda68d);return g;
    }
    private void newPanel(){
        if(panel!=null)root.removeView(panel);
        panel=new FrameLayout(this);panel.setBackground(glass(false));panel.setPadding(dp(8),dp(8),dp(8),dp(8));panel.setClickable(true);
        ScrollView scroll=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);scroll.addView(rows);panel.addView(scroll,new FrameLayout.LayoutParams(-1,-1));root.addView(panel);positionPanel();
        for(View v:controls.values())v.bringToFront();
    }
    private void positionPanel(){
        int w=root.getWidth(),h=root.getHeight();int pw=Math.round(w*.25f),ph=Math.round(h*.65f),x=Math.round(w*.016f),y=Math.round(h*.15f);
        if(edge.equals("right"))x=w-pw-x;
        if(edge.equals("top")){pw=Math.min(dp(300),w/2);ph=Math.round(h*.80f);x=w-pw-Math.round(w*.02f);y=Math.round(h*.14f);}
        if(edge.equals("bottom")){x=Math.round(w*.27f);pw=Math.round(w*.46f);ph=Math.round(h*.18f);y=h-ph-Math.round(h*.02f);}
        place(panel,x,y,pw,ph);
    }
    private void addRow(String label,Runnable action){
        TextView v=new TextView(this);v.setText(label);v.setTextColor(0xffeefaff);v.setTextSize(15);v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding(dp(10),dp(7),dp(10),dp(7));v.setMinHeight(dp(36));
        if(action!=null){v.setBackground(glass(true));v.setFocusable(true);v.setOnClickListener(x->action.run());}
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(5);rows.addView(v,lp);
    }
    private void showCategories(){
        newPanel();Iterator<String> it=catalog.keys();while(it.hasNext()){String k=it.next();addRow(k,()->showTypes(k));}
    }
    private void showTypes(String key){
        newPanel();addRow("‹ Înapoi",this::showCategories);addRow(key,null);
        JSONArray array=catalog.optJSONArray(key);if(array==null)return;
        for(int i=0;i<array.length();i++){JSONObject item=array.optJSONObject(i);if(item!=null)addRow(item.optString("name"),null);}
        addRow("Inventar V11; previzualizările și adăugarea widgeturilor nu sunt încă portate.",null);
    }
    private void showMainMenu(){
        newPanel();addRow("Ecran complet / Ieșire fullscreen",()->{full=!full;applyFullscreen();closePanel();});
        addRow("Catalog widgeturi",()->{closePanel();edge="left";showCategories();refreshArrows();});
        addRow("Ieșire din Edit Theme",this::finish);
    }
}
