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
    private NativeV11Canvas scene;
    private NativeV11Art art;
    private FrameLayout diamondTray;
    private JSONObject diamondModels;
    private String diamondGroup="Principale";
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
        art=new NativeV11Art(this);
        try{diamondModels=art.readModels();}catch(Exception e){notice("Catalog Diamond indisponibil");finish();return;}
        scene=new NativeV11Canvas(this,()->closePanel(),art);
        root.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        scene.loadSaved();
        hot("Undo",()->scene.undo(),true);
        hot("Redo",()->scene.redo(),true);
        hot("Salvare",this::showSave,true);
        hot("Șterge",()->{if(!scene.hasSelection()){notice("Selectează un container.");return;}confirm("Ștergi containerul selectat?",()->{scene.delete();closePanel();});},true);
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
        if(diamondTray!=null)positionDiamondTray();
    }
    private void applyFullscreen(){
        getWindow().getDecorView().setSystemUiVisibility(full?5894:0);
    }
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)applyFullscreen();}
    @Override public void onBackPressed(){if(panel!=null)closePanel();else super.onBackPressed();}
    private void closePanel(){if(panel!=null){root.removeView(panel);panel=null;}closeDiamondTray();edge="";refreshArrows();}
    private void refreshArrows(){for(String n:new String[]{"left","right","bottom"})controls.get(n).invalidate();}
    private void toggle(String name){if(edge.equals(name)){closePanel();return;}closePanel();edge=name;
        if(name.equals("left"))showCategories();
        else if(name.equals("top"))showMainMenu();
        else if(name.equals("bottom"))showPages();
        else showProperties();
        refreshArrows();
    }
    private LinearLayout rows;
    private GradientDrawable glass(boolean button){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,button?new int[]{0xff263945,0xff0b1118,0xff14232e}:new int[]{0xea23313b,0xf5080e15,0xf5101b25});
        g.setCornerRadius(dp(button?9:16));g.setStroke(dp(button?1:2),button?0xff8e9ba2:0xffbda68d);return g;
    }
    private void newPanel(){
        closeDiamondTray();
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
        addRow("Diamond",()->{diamondGroup="Principale";showDiamond();});
    }
    private void showTypes(String key){
        newPanel();addRow("‹ Înapoi",this::showCategories);addRow(key,null);
        JSONArray array=catalog.optJSONArray(key);if(array==null)return;
        for(int i=0;i<array.length();i++){
            JSONObject item=array.optJSONObject(i);if(item==null)continue;
            String id=item.optString("id"),label=item.optString("name");
            JSONArray counts=item.optJSONArray("counts");
            int count=Math.max(1,counts==null?1:counts.optInt(1,1));
            for(int j=0;j<count;j++){
                final int variant=j;
                boolean supported=id.equals("text");
                addPreviewRow(label+(count>1?" "+j:""),"previews/"+id+":"+j,supported?()->{scene.add("text",variant);closePanel();}:null);
            }
        }
        addRow("Numai Text liber este implementat în acest lot; celelalte variante sunt inventariate.",null);
    }
    private void showMainMenu(){
        newPanel();addRow("Ecran complet / Ieșire fullscreen",()->{full=!full;applyFullscreen();closePanel();});
        addRow("Catalog widgeturi",()->{closePanel();edge="left";showCategories();refreshArrows();});
        addRow("Straturi și grupuri",()->{closePanel();edge="right";showProperties();refreshArrows();});
        addRow("Culori",this::showColors);
        addRow("Fundaluri",this::showWallpapers);
        addRow("Pagini",()->{closePanel();edge="bottom";showPages();refreshArrows();});
        addRow("Adaugă pagină",()->{scene.addPage();closePanel();});
        addRow("Salvare / Reset / Recover",this::showSave);
        addRow("Export JSON",null);addRow("Import JSON",null);
        addRow("Previzualizare",()->{scene.togglePreview();closePanel();});
        addRow("Recuperează tema anterioară",()->confirm("Recuperezi tema anterioară în editor?",()->{scene.recover();closePanel();}));
        addRow("Deschidere curată",()->confirm("Creezi o temă goală? Tema salvată nu se șterge.",()->{scene.reset();closePanel();}));
        addRow("Ieșire din Edit Theme",this::finish);
    }
    private void confirm(String text,Runnable action){
        new android.app.AlertDialog.Builder(this).setMessage(text).setNegativeButton("Cancel",null).setPositiveButton("OK",(d,w)->action.run()).show();
    }
    private void showSave(){
        if(panel==null){edge="top";}
        newPanel();addRow("Salvare",()->{notice(scene.save()?"Tema a fost salvată local.":"Salvare nereușită");closePanel();});
        addRow("Reset",()->confirm("Creezi o temă goală?",()->{scene.reset();closePanel();}));
        addRow("Recover",()->confirm("Recuperezi tema anterioară?",()->{scene.recover();closePanel();}));
    }
    private void showPages(){
        newPanel();for(int i=0;i<scene.pageCount();i++){final int index=i;addRow(scene.pageName(i),()->{scene.goPage(index);closePanel();});}
        addRow("Adaugă pagină",()->{scene.addPage();closePanel();});
        addRow("Șterge pagina",()->confirm("Are you sure you want to remove this screen?",()->{scene.deletePage();closePanel();}));
        addRow("Mută pagina înainte",()->{scene.movePage(-1);showPages();});
        addRow("Mută pagina după",()->{scene.movePage(1);showPages();});
    }
    private void showProperties(){
        newPanel();addRow("Container standard",()->{scene.add("container",0);closePanel();});
        addRow("Diamond",()->{edge="left";diamondGroup="Principale";showDiamond();refreshArrows();});
        if(scene.hasSelection()){
            if(scene.isDiamond())addRow("Diamond · Proprietăți",this::showDiamondProperties);
            else addRow("Text liber",()->{final EditText e=new EditText(this);e.setText(scene.selectedText());new android.app.AlertDialog.Builder(this).setTitle("Text liber").setView(e).setNegativeButton("Cancel",null).setPositiveButton("OK",(d,w)->{scene.editText(e.getText().toString());closePanel();}).show();});
            addRow("Șterge",()->confirm("Ștergi containerul selectat?",()->{scene.delete();closePanel();}));
        }
        if(scene.hasSelection()){
            addRow("Layers widget",this::showLayers);
            addRow("Proprietăți strat / grup · BID",this::showLayerProperties);
            addRow("Background widgets",this::showBoxStyles);
        }
    }

    private void closeDiamondTray(){if(diamondTray!=null){root.removeView(diamondTray);diamondTray=null;}}
    private void positionDiamondTray(){
        int w=root.getWidth(),h=root.getHeight();
        place(diamondTray,Math.round(w*.27f),Math.round(h*.79f),Math.round(w*.70f),Math.round(h*.19f));
    }
    private void showDiamond(){
        newPanel();addRow("‹",this::showCategories);addRow("Diamond",null);
        LinkedHashSet<String> groups=new LinkedHashSet<>();groups.add("Toate");
        Iterator<String> keys=diamondModels.keys();
        while(keys.hasNext()){JSONObject m=diamondModels.optJSONObject(keys.next());groups.add(m.optString("group"));}
        for(String g:groups)addRow((diamondGroup.equals(g)?"✓ ":"")+g,()->{diamondGroup=g;showDiamond();});
        diamondTray=new FrameLayout(this);diamondTray.setBackground(glass(false));diamondTray.setClickable(true);
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setFillViewport(false);scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout cards=new LinearLayout(this);cards.setOrientation(LinearLayout.HORIZONTAL);cards.setPadding(dp(6),dp(4),dp(6),dp(4));
        scroll.addView(cards,new FrameLayout.LayoutParams(-2,-1));
        diamondTray.addView(scroll,new FrameLayout.LayoutParams(-1,-1));root.addView(diamondTray);positionDiamondTray();
        Iterator<String> it=diamondModels.keys();
        while(it.hasNext()){
            String key=it.next();JSONObject m=diamondModels.optJSONObject(key);
            if(!diamondGroup.equals("Toate")&&!diamondGroup.equals(m.optString("group")))continue;
            String name=m.optString("name");float ratio=(float)(m.optDouble("w",1)/m.optDouble("h",1));
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);card.setBackground(glass(true));card.setPadding(dp(5),dp(3),dp(5),dp(3));
            View image=new View(this){@Override protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight(),dw=Math.min(w,h*ratio),dh=dw/ratio;
                art.draw(c,new RectF((w-dw)/2,(h-dh)/2,(w+dw)/2,(h+dh)/2),key,72,100,true);
            }};
            card.addView(image,new LinearLayout.LayoutParams(-1,0,1f));
            TextView label=new TextView(this);label.setText(name);label.setTextSize(12);label.setTextColor(0xffeee5db);label.setGravity(Gravity.CENTER);
            card.addView(label,new LinearLayout.LayoutParams(-1,-2));
            card.setContentDescription("Diamond "+name);card.setFocusable(true);
            card.setOnClickListener(v->{scene.addDiamond(key,ratio);closePanel();});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(145),-1);lp.rightMargin=dp(6);cards.addView(card,lp);
        }
        for(View v:controls.values())v.bringToFront();
    }
    private void showDiamondProperties(){
        newPanel();addRow("Diamond",null);
        addSlider("Glass",scene.diamondValue("glass",72),"glass");
        addSlider("Rim",scene.diamondValue("rim",100),"rim");
        addRow("OK",this::closePanel);
    }
    private void addSlider(String label,int value,String field){
        TextView text=new TextView(this);text.setTextColor(0xffeefaff);text.setText(label+" "+value+"%");rows.addView(text);
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(value);rows.addView(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onStartTrackingTouch(SeekBar s){scene.beginPropertyEdit();}
            @Override public void onProgressChanged(SeekBar s,int progress,boolean fromUser){if(fromUser){scene.setDiamondValue(field,progress);text.setText(label+" "+progress+"%");}}
            @Override public void onStopTrackingTouch(SeekBar s){scene.endPropertyEdit();}
        });
    }

    private void showLayers(){
        newPanel();addRow("Layers widget",null);
        if(!scene.hasSelection())return;
        addRow("＋ Adaugă strat",()->chooseLayerType(false));
        for(int i=0;i<scene.layerCount();i++){final int index=i;addRow((i==scene.activeLayerIndex()?"✓ ":"")+scene.layerName(i),()->{scene.chooseLayer(index);showLayers();});}
        addRow("↑",()->{scene.reorderLayer(-1);showLayers();});addRow("↓",()->{scene.reorderLayer(1);showLayers();});
        addRow("⇄ Înlocuiește stratul",()->chooseLayerType(true));
        addRow("✕ Șterge stratul",()->confirm("Ștergi stratul selectat?",()->{scene.removeLayer();showLayers();}));
        addRow("Proprietăți strat / grup · BID",this::showLayerProperties);
        showGroupStrip();
    }
    private void chooseLayerType(boolean replace){
        newPanel();addRow("‹",this::showLayers);
        addRow("Text liber",()->{if(replace)scene.replaceLayer("text");else scene.addLayer("text");showLayers();});
        addRow("Container standard",()->{if(replace)scene.replaceLayer("container");else scene.addLayer("container");showLayers();});
        addRow("Alte tipuri — încă neportate ca straturi",null);
    }
    private void showGroupStrip(){
        closeDiamondTray();diamondTray=new FrameLayout(this);diamondTray.setBackground(glass(false));diamondTray.setClickable(true);
        HorizontalScrollView scroll=new HorizontalScrollView(this);LinearLayout strip=new LinearLayout(this);strip.setOrientation(LinearLayout.HORIZONTAL);scroll.addView(strip);
        for(int i=0;i<scene.groupCount();i++){final int index=i;groupButton(strip,(i==scene.activeGroupIndex()?"✓ ":"")+scene.groupName(i)+" "+(i+1),()->{scene.chooseGroup(index);showLayers();});}
        groupButton(strip,"＋ Grup",()->{scene.addGroup();showLayers();});groupButton(strip,"←",()->{scene.reorderGroup(-1);showLayers();});groupButton(strip,"→",()->{scene.reorderGroup(1);showLayers();});
        groupButton(strip,"✕ Grup",()->confirm(scene.groupCount()==1?"Ștergi ultima grupă și căsuța?":"Ștergi grupul selectat?",()->{scene.removeGroup();if(scene.hasSelection())showLayers();else closePanel();}));
        diamondTray.addView(scroll,new FrameLayout.LayoutParams(-1,-1));root.addView(diamondTray);positionDiamondTray();for(View v:controls.values())v.bringToFront();
    }
    private void groupButton(LinearLayout parent,String name,Runnable action){
        Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setTextColor(0xffeefaff);b.setBackground(glass(true));b.setOnClickListener(v->action.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-1);lp.rightMargin=dp(5);parent.addView(b,lp);
    }
    private void textField(String title,String value,java.util.function.Consumer<String> action){
        addRow(title+" · "+value,()->{EditText e=new EditText(this);e.setText(value);new android.app.AlertDialog.Builder(this).setTitle(title).setView(e).setNegativeButton("Cancel",null).setPositiveButton("OK",(d,w)->{action.accept(e.getText().toString());showLayerProperties();}).show();});
    }
    private void showLayerProperties(){
        newPanel();addRow("‹",this::showLayers);if(!scene.hasSelection())return;
        textField("Nume grup",scene.groupName(scene.activeGroupIndex()),scene::renameGroup);
        if(scene.layerCount()==0)return;
        textField("Name",scene.layerString("name",""),v->scene.setLayerString("name",v));
        if(scene.layerKind().equals("text"))textField("Text liber",scene.selectedText(),scene::editText);
        for(String k:new String[]{"x","y","w","h","font","opacity"}){
            String label=k.equals("font")?"Dimensiune text":k.equals("opacity")?"Transparență":k.toUpperCase()+" %";
            textField(label,Double.toString(scene.layerNumber(k,k.equals("w")||k.equals("h")?100:k.equals("font")?30:k.equals("opacity")?1:0)),v->{try{scene.setLayerNumber(k,Double.parseDouble(v.replace(',','.')));}catch(NumberFormatException ex){notice("Valoare numerică invalidă");}});
        }
        addRow("Font",()->new android.app.AlertDialog.Builder(this).setTitle("Font").setItems(new String[]{"system-ui","serif","monospace","sans-serif"},(d,i)->{scene.setLayerString("fontFamily",new String[]{"sans-serif","serif","monospace","sans-serif"}[i]);showLayerProperties();}).show());
        if(scene.isDiamond())addRow("Diamond · Proprietăți",this::showDiamondProperties);
        addRow("Activare grup la eveniment — neportată",null);
        addRow("Show the widget when — neportată",null);
        addRow("Choose what to launch — neportată",null);
        addRow("OK",this::closePanel);
    }

    private void addPreviewRow(String label,String asset,Runnable action){
        Bitmap b=art.original(asset,true);
        if(b==null){addRow(label,action);return;}
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setOrientation(LinearLayout.HORIZONTAL);row.setPadding(dp(6),dp(4),dp(6),dp(4));
        ImageView icon=new ImageView(this);icon.setImageBitmap(b);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(icon,new LinearLayout.LayoutParams(dp(72),dp(44)));
        TextView text=new TextView(this);text.setTextColor(0xffeefaff);text.setText(label);text.setTextSize(13);row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        row.setBackground(glass(true));row.setContentDescription(label);if(action!=null)row.setOnClickListener(v->action.run());else row.setAlpha(.8f);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(4);rows.addView(row,lp);
    }
    private void showColors(){
        edge="right";newPanel();String[] keys={"wall","widget","text","accent"},labels={"Color Wallpaper","Background widgets","Widget text","The implication of widgets"};
        for(int i=0;i<keys.length;i++){final String key=keys[i],label=labels[i];addRow(label,()->showColorSliders(key,label));}
        refreshArrows();
    }
    private void showColorSliders(String key,String label){
        newPanel();addRow("‹",this::showColors);addRow(label,null);
        View sample=new View(this){Paint p=new Paint();@Override protected void onDraw(Canvas c){p.setColor(scene.resolvedColor(key));c.drawRect(0,0,getWidth(),getHeight(),p);}};
        rows.addView(sample,new LinearLayout.LayoutParams(-1,dp(48)));
        for(String field:new String[]{"hue","alpha","light"}){
            TextView title=new TextView(this);title.setTextColor(Color.WHITE);title.setText(field+" "+scene.colorValue(key,field));rows.addView(title);
            SeekBar slider=new SeekBar(this);slider.setMax(field.equals("hue")?360:100);slider.setProgress(scene.colorValue(key,field));rows.addView(slider);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar s){scene.beginPropertyEdit();}
                public void onProgressChanged(SeekBar s,int progress,boolean user){if(user){scene.setColorValue(key,field,progress);title.setText(field+" "+progress);sample.invalidate();}}
                public void onStopTrackingTouch(SeekBar s){scene.endPropertyEdit();}
            });
        }
        addRow("OK",this::closePanel);
    }
    private void showWallpapers(){
        edge="right";newPanel();addRow("Choose Wallpaper",this::showWallpaperChoices);
        addRow("Live Wallpaper Android",null);addRow("CL live Wallpaper",null);addRow("BID original",()->{scene.selectWallpaper("official");closePanel();});refreshArrows();
    }
    private void showWallpaperChoices(){
        newPanel();addRow("‹",this::showWallpapers);
        addRow("Gallery — import încă neportat",null);
        for(String name:new String[]{"bg_theme_2.jpg","bg_applications.jpg","bg_theme_2_ver.jpg","bg_theme_1.jpg","bg_theme_3.jpg","ruby"})addPreviewRow(name,"wallpapers/"+name,()->{scene.selectWallpaper("wallpapers/"+name);closePanel();});
        for(String name:new String[]{"wall1_0","wall1_1","wall1_2","wall1_3","wall2_0","wall2_1","wall2_2","wall3_0","wall3_1","wall3_2"})addPreviewRow(name,"CLP11/"+name,()->{scene.selectWallpaper("CLP11/"+name);closePanel();});
        addRow("Color",()->{scene.selectWallpaper("solid");showColorSliders("wall","Color Wallpaper");});
        addRow("None",()->{scene.selectWallpaper("black");closePanel();});
        addRow("BID original",()->{scene.selectWallpaper("official");closePanel();});
    }
    private void showBoxStyles(){
        newPanel();for(String style:new String[]{"none","solid","soft","round"}){String label=style.substring(0,1).toUpperCase()+style.substring(1);addRow(label,()->{scene.setBoxStyle(style);closePanel();});}
    }
}
