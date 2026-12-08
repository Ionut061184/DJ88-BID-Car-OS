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
    private NativeV11Instruments instruments;
    private NativeV11Gps gps;
    private NativeV11Gnss gnss;
    private NativeV11Orientation orientation;
    private NativeV11Map mapOverlay;
    private NativeV11WidgetHost widgetHost;
    private FrameLayout widgetOverlay;
    private JSONObject widgetConfig;
    private int activeWidgetId=-1;
    private JSONObject mapConfig;
    private NativeV11Weather weather;
    private boolean weatherEnabled;
    private final android.os.Handler ticks=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){if(instruments!=null)instruments.poll();if(scene!=null)scene.invalidate();checkVideo();checkMap();checkWidget();ticks.postDelayed(this,1000);}};
    private NativeV11Art art;
    private final NativeV11TextureCache textures=new NativeV11TextureCache();
    private NativeV11FrameMonitor frameMonitor;
    private FrameLayout diamondTray;
    private JSONObject diamondModels;
    private String diamondGroup="Principale";
    private int diamondIntent=0;
    private JSONObject importShapeDraft;
    private boolean importShapeCreate;
    private static final int PICK_SHAPE=7110,PICK_LAYER=7111,PICK_VIDEO=7112,PICK_WALL=7113,PICK_FAVORITE=7114,EXPORT_JSON=7130,IMPORT_JSON=7131,EXPORT_ZIP=7132,IMPORT_ZIP=7133;
    private final java.util.concurrent.ExecutorService transferWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private android.app.AlertDialog transferDialog;
    private boolean transferBusy,transferDestroyed;
    private boolean videoReplace;
    private int favoriteIconIndex=-1;
    private String favoriteIconTarget="";
    private JSONObject videoConfig;
    private NativeV11LocalVideo videoOverlay;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=new FrameLayout(this);
        root.setBackgroundColor(0xff080e15);
        artwork=new ImageView(this);
        // HTML V11 official stage uses background-size: 100% 100%.
        artwork.setScaleType(ImageView.ScaleType.FIT_XY);
        try{
            Bitmap bitmap=textures.asset(this,"facade.webp");
            if(bitmap==null||bitmap.getWidth()!=2048||bitmap.getHeight()!=1152)throw new IOException("Unexpected artwork dimensions");
            artwork.setImageBitmap(bitmap);
        }catch(IOException e){Toast.makeText(this,"Fațada V11 indisponibilă",Toast.LENGTH_LONG).show();finish();return;}
        try(InputStream in=getAssets().open("v11_native/catalog.json")){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
            while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            catalog=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
        }catch(Exception e){Toast.makeText(this,"Catalogul V11 indisponibil",Toast.LENGTH_LONG).show();finish();return;}
        root.addView(artwork,new FrameLayout.LayoutParams(-1,-1));
        art=new NativeV11Art(this,textures);
        try{diamondModels=art.readModels();}catch(Exception e){notice("Catalog Diamond indisponibil");finish();return;}
        instruments=new NativeV11Instruments(this,textures);
        scene=new NativeV11Canvas(this,()->closePanel(),art,this::runNativeAction,instruments,textures);
        scene.setContainerControls(action->{
            if(action==0){edge="right";showLayers();refreshArrows();}
            else if(action==1)confirm("Ștergi întreaga căsuță?",()->{scene.delete();closePanel();});
            else if(action==2){edge="right";showBoxStyles();refreshArrows();}
        });
        gps=new NativeV11Gps(this,fix->{instruments.setFix(fix);scene.invalidate();checkVideo();checkMap();checkWidget();});
        gnss=new NativeV11Gnss(this,(total,used)->{instruments.setSatellites(total,used);scene.invalidate();});
        weather=new NativeV11Weather(this,data->{instruments.setWeather(data);scene.invalidate();});
        orientation=new NativeV11Orientation(this,(heading,pitch,roll)->instruments.setOrientation(heading,pitch,roll));
        weatherEnabled=getPreferences(MODE_PRIVATE).getBoolean("nativeWeatherEnabled",false);
        root.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        widgetHost=new NativeV11WidgetHost(this);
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
        TextView v=new TextView(this);v.setGravity(Gravity.CENTER);v.setTextColor(0xffeff4f7);v.setTextSize(15);v.setContentDescription(name);v.setFocusable(enabled);v.setEnabled(enabled);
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
    private void place(View v,V11AdaptiveLayout.Box b){place(v,b.x,b.y,b.w,b.h);}
    private V11AdaptiveLayout.Box workspace(){return V11AdaptiveLayout.workspace(root.getWidth(),root.getHeight());}
    private void layoutControls(){
        int w=root.getWidth(),h=root.getHeight();if(w==0||h==0)return;
        V11AdaptiveLayout.Box b=workspace();place(artwork,b);place(scene,b);
        String[] names={"Undo","Redo","Salvare","Șterge","Meniu"};
        // The approved artwork already contains the buttons. Never draw a replacement full-width bar.
        for(int j=0;j<names.length;j++){
            TextView target=(TextView)controls.get(names[j]);
            target.setText("");target.setBackground(null);
            place(target,V11AdaptiveLayout.toolbarTarget(b,j));
        }
        int size=Math.min(Math.min(w,h),dp(44));
        place(controls.get("left"),b.x,b.y+(b.h-size)/2,size,size);
        place(controls.get("right"),b.x+b.w-size,b.y+(b.h-size)/2,size,size);
        place(controls.get("bottom"),(w-size)/2,h-size,size,size);
        if(panel!=null)positionPanel();
        if(diamondTray!=null)positionDiamondTray();
        checkVideo();checkMap();checkWidget();
    }
    private void applyFullscreen(){
        getWindow().getDecorView().setSystemUiVisibility(full?5894:0);
    }
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)applyFullscreen();}
    @Override public void onBackPressed(){if(videoOverlay!=null)stopVideo();else if(mapOverlay!=null)stopMap();else if(widgetOverlay!=null)stopWidget();else if(panel!=null)closePanel();else super.onBackPressed();}
    private void closePanel(){stopVideo();stopMap();stopWidget();if(panel!=null){root.removeView(panel);panel=null;}closeDiamondTray();edge="";refreshArrows();}
    private void refreshArrows(){for(String n:new String[]{"left","right","bottom"}){View v=controls.get(n);if(v!=null)v.invalidate();}}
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
        stopVideo();stopMap();stopWidget();
        closeDiamondTray();
        if(panel!=null)root.removeView(panel);
        panel=new FrameLayout(this);panel.setBackground(glass(false));panel.setPadding(dp(8),dp(8),dp(8),dp(8));panel.setClickable(true);
        ScrollView scroll=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);scroll.addView(rows);panel.addView(scroll,new FrameLayout.LayoutParams(-1,-1));root.addView(panel);positionPanel();
        for(View v:controls.values())v.bringToFront();
    }
    private void positionPanel(){
        int w=root.getWidth(),h=root.getHeight();if(w<=0||h<=0)return;
        place(panel,V11AdaptiveLayout.panel(w,h,workspace(),edge,dp(240),dp(48)));
    }
    private void addRow(String label,Runnable action){
        TextView v=new TextView(this);v.setText(label);v.setTextColor(0xffeefaff);v.setTextSize(15);v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding(dp(10),dp(7),dp(10),dp(7));v.setMinHeight(dp(36));
        if(action!=null){v.setBackground(glass(true));v.setFocusable(true);v.setOnClickListener(x->action.run());}
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(5);rows.addView(v,lp);
    }
    private String lastWidgetCategory="";
    private void showCategories(){
        if(catalog.has(lastWidgetCategory)){showTypes(lastWidgetCategory);return;}
        Iterator<String> keys=catalog.keys();if(keys.hasNext())showTypes(keys.next());
    }
    private void showTypes(String key){
        lastWidgetCategory=key;
        newPanel();
        addRow("Home Screen theme · "+themeName(scene.theme()),this::showThemes);
        addRow("Categorii widgeturi",null);
        Iterator<String> categories=catalog.keys();
        while(categories.hasNext()){
            String category=categories.next();
            addRow((category.equals(key)?"✓ ":"")+category,()->showTypes(category));
        }
        addRow("Diamond",()->{diamondIntent=0;diamondGroup="Principale";showDiamond();});
        addRow("＋ Smart Container",()->showSmartConfig(false));
        JSONArray array=catalog.optJSONArray(key);if(array==null)return;
        LinearLayout cards=openVariantTray();
        for(int i=0;i<array.length();i++){
            JSONObject item=array.optJSONObject(i);if(item==null)continue;
            String id=item.optString("id"),label=item.optString("name");
            JSONArray counts=item.optJSONArray("counts");
            // Match V11: at least one entry, even for types with zero declared variants.
            int count=Math.max(1,counts==null?1:counts.optInt(scene.theme()-1,1));
            for(int j=0;j<count;j++){
                final int variant=j;
                boolean supported=id.equals("system")||id.equals("text")||NativeV11Canvas.decorative(id)||NativeV11Instruments.supports(id);
                final int theme=scene.theme();
                View image=new View(this){
                    private final Paint previewPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
                    @Override protected void onDraw(Canvas canvas){
                        RectF r=new RectF(0,0,getWidth(),getHeight());
                        if(r.isEmpty()||!canvas.getClipBounds().intersects(0,0,getWidth(),getHeight()))return;
                        if(instruments.hasSourceArtwork(id,theme,variant)){
                            instruments.drawSourcePreview(canvas,r,id,theme,variant);return;
                        }
                        Bitmap preview=art.original("previews/"+id+":"+variant,true);
                        if(preview!=null){
                            previewPaint.setColor(Color.WHITE);
                            canvas.drawBitmap(preview,null,NativeV11Images.fit(r,preview.getWidth(),preview.getHeight(),"contain"),previewPaint);return;
                        }
                        if(NativeV11Instruments.supports(id)){
                            instruments.draw(canvas,r,id,theme,variant,0xffeee5db);return;
                        }
                        previewPaint.setColor(0xffaeb9c4);previewPaint.setTextSize(dp(11));previewPaint.setTextAlign(Paint.Align.CENTER);
                        canvas.drawText(id.equals("text")?"DJ88 BID":"—",r.centerX(),r.centerY(),previewPaint);
                    }
                };
                addVariantCard(cards,label+(count>1?" "+variant:"")+(supported?"":" · limitat"),image,supported?()->addCatalogWidget(id,variant):()->showUnavailableWidget(id,label));
            }
        }
        if(key.toLowerCase(java.util.Locale.ROOT).contains("design")){
            addOriginalDesign(cards,"design_frog","Animated design","designfrog_anim");
            if(scene.theme()==1){addOriginalDesign(cards,"designH1","Horizontal line","designH1");addOriginalDesign(cards,"designSolid","Dark square","designSolid");addOriginalDesign(cards,"designSquare1","Design variant 2","designSquare1");addOriginalDesign(cards,"designV1","Vertical line","designV1");}
            else if(scene.theme()==2){addOriginalDesign(cards,"design0","Dark square","design0");addOriginalDesign(cards,"designH2","Horizontal line","designH2");addOriginalDesign(cards,"designV2","Vertical line","designV2");}
            else addOriginalDesign(cards,"designSolid","Dark square","designSolid");
        }
        bringEditorControlsForward();
    }

    private void showMainMenu(){
        newPanel();
        addRow("↩ Înapoi la interfața navigației",this::returnToNavigation);
        addRow("Ecran complet / Ieșire fullscreen",()->{full=!full;applyFullscreen();closePanel();});
        addRow("Catalog widgeturi",()->{closePanel();edge="left";showCategories();refreshArrows();});
        addRow("Straturi și grupuri",()->{closePanel();edge="right";showProperties();refreshArrows();});
        addRow("＋ Smart Container",()->showSmartConfig(false));
        addRow("GPS · activează datele reale",this::enableGps);
        addRow(weatherEnabled?"Meteo GPS · dezactivează":"Meteo GPS și adresă · activează",this::toggleWeather);
        addRow("Diagnostic funcții V11",this::showCapabilityDiagnostics);
        addRow("Diagnostic randare",()->new android.app.AlertDialog.Builder(this).setTitle("Cadre Android").setMessage(frameMonitor==null?"Indisponibil pe această versiune Android":frameMonitor.report()).setPositiveButton("OK",null).show());
        addRow("Audio Player · alege playerul",this::choosePlayer);
        addRow("Acces media Android",this::requestMediaAccess);
        addRow("Eveniment Notificare · "+(notificationEventEnabled()?"Activ":"Oprit"),this::configureNotificationEvent);
        addRow("Calibrare inclinometru",()->confirm("Mașina trebuie să fie staționată pe o suprafață orizontală. Setezi poziția de montaj ca zero relativ?",()->{notice(instruments.calibrateTilt()?"Zero relativ salvat":"Staționare sau senzor neconfirmat.");scene.invalidate();closePanel();}));
        addRow("Resetează calibrarea inclinometrului",()->{instruments.resetTilt();scene.invalidate();closePanel();});
        addRow("Resetează statisticile GPS",()->confirm("Resetezi statisticile acestei sesiuni?",()->{instruments.resetTrip();scene.invalidate();closePanel();}));
        addRow("Home Screen theme",this::showThemes);
        addRow("Culori",this::showColors);
        addRow("Fundaluri",this::showWallpapers);
        addRow("Pagini",()->{closePanel();edge="bottom";showPages();refreshArrows();});
        addRow("Adaugă pagină",()->{scene.addPage();closePanel();});
        addRow("Salvare / Reset / Recover",this::showSave);
        addRow("Export JSON",()->pickTheme(EXPORT_JSON));addRow("Import JSON",()->pickTheme(IMPORT_JSON));
        addRow("Export pachet temă + imagini",()->pickTheme(EXPORT_ZIP));addRow("Import pachet temă + imagini",()->pickTheme(IMPORT_ZIP));
        addRow("Previzualizare",()->{scene.togglePreview();closePanel();});
        addRow("Recuperează tema anterioară",()->confirm("Recuperezi tema anterioară în editor?",()->{scene.recover();closePanel();}));
        addRow("Deschidere curată",()->confirm("Creezi o temă goală? Tema salvată nu se șterge.",()->{scene.reset();closePanel();}));
    }
    private void returnToNavigation(){
        closePanel();
        finish(); // Return to the existing BID MainActivity, not the Android HOME screen.
    }
    private void confirm(String text,Runnable action){
        new android.app.AlertDialog.Builder(this).setMessage(text).setNegativeButton("Cancel",null).setPositiveButton("OK",(d,w)->action.run()).show();
    }
    private void showSave(){
        if(panel==null){edge="top";}
        newPanel();addRow("Salvare",()->{notice(scene.save()?"Tema a fost salvată local.":"Salvare nereușită");closePanel();});
        addRow("Reset",()->confirm("Creezi o temă goală?",()->{scene.reset();closePanel();}));
        addRow("Recover",()->confirm("Recuperezi tema anterioară?",()->{scene.recover();closePanel();}));
        addRow("Export JSON",()->pickTheme(EXPORT_JSON));addRow("Import JSON",()->pickTheme(IMPORT_JSON));addRow("Export pachet + imagini",()->pickTheme(EXPORT_ZIP));addRow("Import pachet + imagini",()->pickTheme(IMPORT_ZIP));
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
        addRow("＋ Container · Forme BID avansate",()->showShapeEditor(true,NativeV11Shape.defaults()));
        addRow("＋ Smart Container",()->showSmartConfig(false));
        addRow("Diamond",()->{edge="left";diamondIntent=0;diamondGroup="Principale";showDiamond();refreshArrows();});
        if(scene.hasSelection()){
            addRow("Aplicații instalate",()->showInstalled(true,false));
            addRow("Adresă URL / YouTube",()->showYoutube(true));
            if(scene.smart()!=null){addRow("Smart Container · configurare",()->showSmartConfig(true));
                addRow(scene.smart().optBoolean("interactive")?"Mod editare":"Mod interactiv",()->{scene.toggleSmart();showProperties();});
                addRow("Elimină asocierea",()->confirm("Elimini asocierea aplicației?",()->{scene.clearSmart();showProperties();}));
            }
            textField("Culoare individuală",String.format(java.util.Locale.ROOT,"#%06X",scene.individualColor()&0xffffff),v->{try{scene.setIndividualColor(Color.parseColor(v));}catch(Exception e){notice("Culoare invalidă");}});
        if(scene.isDiamond())addRow("Diamond · Proprietăți",this::showDiamondProperties);
            else addRow("Text liber",()->{final EditText e=new EditText(this);e.setText(scene.selectedText());new android.app.AlertDialog.Builder(this).setTitle("Text liber").setView(e).setNegativeButton("Cancel",null).setPositiveButton("OK",(d,w)->{scene.editText(e.getText().toString());closePanel();}).show();});
            addRow("Șterge",()->confirm("Ștergi containerul selectat?",()->{scene.delete();closePanel();}));
        }
        if(scene.hasSelection()){
            addRow("Layers widget",this::showLayers);
            addRow("Proprietăți strat / grup · BID",this::showLayerProperties);
            addRow("Geometrie container (%)",this::showBoxGeometry);
            addRow(scene.editingContent()?"Redimensionează containerul":"Redimensionează conținutul selectat",()->{scene.toggleContentEditing();closePanel();});
            addRow("Background widgets",this::showBoxStyles);
            addRow("Formă container",()->showShapeEditor(false,scene.shapeDraft()));
        }
    }

    private void closeDiamondTray(){if(diamondTray!=null){root.removeView(diamondTray);diamondTray=null;}}
    private void positionDiamondTray(){
        int w=root.getWidth(),h=root.getHeight();
        place(diamondTray,V11AdaptiveLayout.tray(w,h,workspace()));
    }
    // Shared Diamond-style filmstrip for every widget family.
    private LinearLayout openVariantTray(){
        closeDiamondTray();
        diamondTray=new FrameLayout(this);diamondTray.setBackground(glass(false));diamondTray.setClickable(true);
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setFillViewport(false);scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout cards=new LinearLayout(this);cards.setOrientation(LinearLayout.HORIZONTAL);cards.setPadding(dp(6),dp(4),dp(6),dp(4));
        scroll.addView(cards,new FrameLayout.LayoutParams(-2,-1));
        diamondTray.addView(scroll,new FrameLayout.LayoutParams(-1,-1));root.addView(diamondTray);positionDiamondTray();
        return cards;
    }
    private void attachSmartOverlay(View child){FrameLayout clip=new FrameLayout(this);clip.setClipChildren(true);clip.setClipToPadding(true);clip.addView(child,new FrameLayout.LayoutParams(1,1));root.addView(clip,new FrameLayout.LayoutParams(1,1));}
    private void detachSmartOverlay(View child){if(child.getParent() instanceof FrameLayout){FrameLayout clip=(FrameLayout)child.getParent();clip.removeView(child);root.removeView(clip);}}
    private boolean layoutSmartOverlay(View child,JSONObject config,RectF r){
        RectF outer=scene.smartContainerBounds(config);if(outer==null||!(child.getParent() instanceof FrameLayout))return false;
        FrameLayout clip=(FrameLayout)child.getParent();V11AdaptiveLayout.Box b=workspace();
        int left=Math.round(outer.left),top=Math.round(outer.top),w=Math.round(outer.width()),h=Math.round(outer.height());
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)clip.getLayoutParams();if(p.leftMargin!=b.x+left||p.topMargin!=b.y+top||p.width!=w||p.height!=h)place(clip,b.x+left,b.y+top,w,h);
        int x=Math.round(r.left)-left,y=Math.round(r.top)-top,cw=Math.round(r.width()),ch=Math.round(r.height());
        FrameLayout.LayoutParams cp=(FrameLayout.LayoutParams)child.getLayoutParams();boolean resized=cp.width!=cw||cp.height!=ch;
        if(cp.leftMargin!=x||cp.topMargin!=y||resized)place(child,x,y,cw,ch);
        return resized;
    }
    private void bringEditorControlsForward(){for(View v:controls.values())v.bringToFront();}
    private void addVariantCard(LinearLayout cards,String name,View image,Runnable action){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);card.setBackground(glass(true));card.setPadding(dp(5),dp(3),dp(5),dp(3));
        card.addView(image,new LinearLayout.LayoutParams(-1,0,1f));
        TextView label=new TextView(this);label.setText(name+(action==null?" · neportat":""));label.setTextSize(12);label.setTextColor(0xffeee5db);label.setGravity(Gravity.CENTER);
        card.addView(label,new LinearLayout.LayoutParams(-1,-2));card.setContentDescription(name);
        if(action!=null){card.setFocusable(true);card.setOnClickListener(v->action.run());}
        else {card.setAlpha(.75f);card.setContentDescription(name+" — neportat");}
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Math.max(dp(88),Math.min(dp(145),V11AdaptiveLayout.tray(root.getWidth(),root.getHeight(),workspace()).w/3)),-1);lp.rightMargin=dp(6);cards.addView(card,lp);
    }
    private void showDiamond(){
        newPanel();addRow("‹",this::showCategories);addRow("Diamond",null);
        LinkedHashSet<String> groups=new LinkedHashSet<>();groups.add("Toate");
        Iterator<String> keys=diamondModels.keys();
        while(keys.hasNext()){JSONObject m=diamondModels.optJSONObject(keys.next());groups.add(m.optString("group"));}
        for(String g:groups)addRow((diamondGroup.equals(g)?"✓ ":"")+g,()->{diamondGroup=g;showDiamond();});
        LinearLayout cards=openVariantTray();
        Iterator<String> it=diamondModels.keys();
        while(it.hasNext()){
            String key=it.next();JSONObject m=diamondModels.optJSONObject(key);
            if(!diamondGroup.equals("Toate")&&!diamondGroup.equals(m.optString("group")))continue;
            String name=m.optString("name");float ratio=(float)(m.optDouble("w",1)/m.optDouble("h",1));
            View image=new View(this){@Override protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight(),dw=Math.min(w,h*ratio),dh=dw/ratio;
                art.draw(c,new RectF((w-dw)/2,(h-dh)/2,(w+dw)/2,(h+dh)/2),key,72,100,true);
            }};
            addVariantCard(cards,name,image,()->{if(diamondIntent==0){scene.addDiamond(key,ratio);closePanel();}else{scene.addDiamondLayer(key,name,diamondIntent==2);diamondIntent=0;edge="right";showLayers();}});
        }
        bringEditorControlsForward();
    }
    private void showDiamondProperties(){
        newPanel();addRow("Diamond",null);
        addSlider("Glass",scene.diamondValue("glass",72),"glass");
        addSlider("Rim",scene.diamondValue("rim",100),"rim");
        addRow("Schimbă modelul",()->{diamondIntent=2;diamondGroup="Toate";edge="left";showDiamond();});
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
        addRow("Diamond",()->{diamondIntent=replace?2:1;diamondGroup="Toate";edge="left";showDiamond();});
        for(java.util.Iterator<String> categories=catalog.keys();categories.hasNext();){JSONArray items=catalog.optJSONArray(categories.next());if(items==null)continue;for(int n=0;n<items.length();n++){JSONObject item=items.optJSONObject(n);if(item==null)continue;String id=item.optString("id");if(id.equals("text")||!(NativeV11Canvas.decorative(id)||NativeV11Instruments.supports(id)))continue;addRow(item.optString("name",id),()->{if(replace)scene.replaceLayer(id);else scene.addLayer(id);showLayers();});}}
    }
    private void showGroupStrip(){
        closeDiamondTray();diamondTray=new FrameLayout(this);diamondTray.setBackground(glass(false));diamondTray.setClickable(true);
        HorizontalScrollView scroll=new HorizontalScrollView(this);LinearLayout strip=new LinearLayout(this);strip.setOrientation(LinearLayout.HORIZONTAL);scroll.addView(strip);
        for(int i=0;i<scene.groupCount();i++){final int index=i;groupButton(strip,(i==scene.activeGroupIndex()?"✓ ":"")+scene.groupName(i)+" "+(i+1),()->{scene.chooseGroup(index);showLayers();});}
        groupButton(strip,"＋ Grup",()->{scene.addGroup();showLayers();});groupButton(strip,"←",()->{scene.reorderGroup(-1);showLayers();});groupButton(strip,"→",()->{scene.reorderGroup(1);showLayers();});
        groupButton(strip,"✕ Grup",()->{if(scene.groupCount()<=1){notice("Păstrează cel puțin un grup.");return;}confirm("Ștergi grupul selectat?",()->{scene.removeGroup();showLayers();});});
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
        if(scene.layerCount()==0){addRow("Activare grup la eveniment · "+scene.groupEvent(),()->showEvents(true));addRow("＋ Adaugă strat",()->chooseLayerType(false));addRow("OK",this::closePanel);return;}
        textField("Name",scene.layerString("name",""),v->scene.setLayerString("name",v));
        addRow("Redimensionează conținutul cu un deget",()->{if(!scene.editingContent())scene.toggleContentEditing();closePanel();});
        addRow("Scalare · "+(scene.layerString("resizeMode","stretch").equals("proportional")?"Proporțională":"Independentă X/Y"),()->{scene.setLayerString("resizeMode",scene.layerString("resizeMode","stretch").equals("proportional")?"stretch":"proportional");showLayerProperties();});
        addRow("Săgețile deplasează conținutul cu 1 pixel. La margine se micșorează automat fără tăiere, iar la revenire își recuperează dimensiunea.",null);
        if(scene.layerKind().equals("text"))textField("Text liber",scene.selectedText(),scene::editText);
        for(String k:new String[]{"x","y","w","h","font","opacity"}){
            String label=k.equals("font")?"Dimensiune text":k.equals("opacity")?"Transparență":k.toUpperCase()+" %";
            textField(label,Double.toString(scene.layerNumber(k,k.equals("w")||k.equals("h")?100:k.equals("font")?30:k.equals("opacity")?1:0)),v->{try{scene.setLayerNumber(k,Double.parseDouble(v.replace(',','.')));}catch(NumberFormatException ex){notice("Valoare numerică invalidă");}});
        }
        addRow("Font",()->new android.app.AlertDialog.Builder(this).setTitle("Font").setItems(new String[]{"system-ui","serif","monospace","sans-serif"},(d,i)->{scene.setLayerString("fontFamily",new String[]{"sans-serif","serif","monospace","sans-serif"}[i]);showLayerProperties();}).show());
        if(scene.isDiamond())addRow("Diamond · Proprietăți",this::showDiamondProperties);
        if(scene.layerKind().equals("o_favorite")||scene.layerKind().equals("o_favorite_h"))addRow("Configurează favorite",this::showFavorites);
        if(scene.layerKind().equals("o_car"))addRow("Schimbă sigla mașinii",()->pickImage(PICK_LAYER));
        if(scene.layerKind().equals("o_app")||scene.layerKind().equals("o_app_icon")){
            addRow("Alege / schimbă aplicația",()->showInstalled(false,true));
            if(!scene.layerString("target","").isEmpty()){
                textField("Rename",scene.layerString("actionLabel",""),v->{if(!v.trim().isEmpty())scene.setLayerString("actionLabel",v.trim());});
                if(scene.layerKind().equals("o_app"))addRow("Show name · "+(scene.appShowName()?"Da":"Nu"),()->{scene.toggleAppName();showLayerProperties();});
                addRow("To change the icon · galerie",()->showIconGallery(-1));
                addRow("Dimensiuni iconiță",()->showIconGeometry(-1));
                addRow("AutoCorrect icon · "+(scene.autoCorrectIcon()?"Da":"Nu"),()->{scene.toggleAutoCorrectIcon();showLayerProperties();});
                addRow("Pictogramă originală Android",()->{scene.setFavoriteIcon(-1,"");showLayerProperties();});
                addRow("Clear selection",()->confirm("Elimini aplicația aleasă?",()->{scene.clearApp();showLayerProperties();}));
            }
        }
        textField("Culoare individuală strat",String.format(java.util.Locale.ROOT,"#%06X",scene.individualColor()&0xffffff),v->{try{scene.setIndividualColor(Color.parseColor(v));}catch(Exception e){notice("Culoare invalidă");}});
        if(scene.layerKind().equals("animation")||scene.layerKind().equals("o_animation"))addRow("Animație · reglaje",this::showAnimationSettings);
        addRow("Imagine originală / iconiță",()->pickImage(PICK_LAYER));
        addRow("Încadrare imagine · "+scene.layerString("imageFit","contain"),()->new android.app.AlertDialog.Builder(this).setTitle("Imagine").setItems(new String[]{"Păstrează integral","Umple containerul"},(dlg,n)->{scene.setLayerString("imageFit",n==0?"contain":"cover");showLayerProperties();}).show());
        addRow("Elimină imaginea stratului",()->{scene.clearLayerImage();showLayerProperties();});
        addRow("Activare grup la eveniment · "+scene.groupEvent(),()->showEvents(true));
        addRow("Show the widget when · "+scene.layerString("show","none"),()->showEvents(false));
        addRow("Choose what to launch · "+scene.layerString("action","Empty"),this::showActions);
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
        addRow("Live Wallpaper Android",null);addRow("CL live Wallpaper",this::showOriginalLiveWallpapers);addRow("BID original",()->{scene.selectWallpaper("official");closePanel();});refreshArrows();
    }
    private void showWallpaperChoices(){
        newPanel();addRow("‹",this::showWallpapers);
        addRow("Gallery · imagine originală",()->pickImage(PICK_WALL));
        for(String name:new String[]{"bg_theme_2.jpg","bg_applications.jpg","bg_theme_2_ver.jpg","bg_theme_1.jpg","bg_theme_3.jpg","ruby"})addPreviewRow(name,"wallpapers/"+name,()->{scene.selectWallpaper("wallpapers/"+name);closePanel();});
        for(String name:new String[]{"wall1_0","wall1_1","wall1_2","wall1_3","wall2_0","wall2_1","wall2_2","wall3_0","wall3_1","wall3_2"})addPreviewRow(name,"CLP11/"+name,()->{scene.selectWallpaper("CLP11/"+name);closePanel();});
        addRow("Color",()->{scene.selectWallpaper("solid");showColorSliders("wall","Color Wallpaper");});
        addRow("None",()->{scene.selectWallpaper("black");closePanel();});
        addRow("BID original",()->{scene.selectWallpaper("official");closePanel();});
    }
    private void boxField(String label,String value,java.util.function.Consumer<String> action,Runnable refresh){
        addRow(label+" · "+value,()->{EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);
            new android.app.AlertDialog.Builder(this).setTitle(label).setView(e).setNegativeButton("Cancel",null).setPositiveButton("OK",(d,w)->{action.accept(e.getText().toString());refresh.run();}).show();});
    }
    private void showBoxGeometry(){
        newPanel();if(!scene.hasSelection())return;addRow("‹ Înapoi",this::showProperties);
        for(String k:new String[]{"x","y","w","h"})boxField(k.toUpperCase()+" %",Double.toString(scene.boxNumber(k,k.equals("w")||k.equals("h")?25:0)),v->{try{if(!scene.setBoxNumber(k,Double.parseDouble(v.replace(',','.'))))notice("Valoare invalidă");}catch(NumberFormatException e){notice("Valoare invalidă");}},this::showBoxGeometry);
        addRow("OK",this::closePanel);
    }
    private void showBoxStyles(){
        newPanel();if(!scene.hasSelection())return;addRow("‹ Înapoi",this::showProperties);
        addRow("Forme BID · avansat",()->showShapeEditor(false,scene.shapeDraft()));
        for(String style:new String[]{"none","solid","soft","round"}){String label=style.substring(0,1).toUpperCase()+style.substring(1);addRow(label,()->{scene.setBoxStyle(style);showBoxStyles();});}
        boxField("Culoare proprie (fundal standard)",String.format(java.util.Locale.ROOT,"#%06X",scene.boxColor()&0xffffff),v->{try{scene.setBoxColor(Color.parseColor(v));}catch(Exception e){notice("Culoare invalidă");}},this::showBoxStyles);
        addRow("Culoare implicită",()->{scene.resetBoxColor();showBoxStyles();});
        TextView opacityTitle=new TextView(this);opacityTitle.setTextColor(Color.WHITE);rows.addView(opacityTitle);
        SeekBar opacity=new SeekBar(this);opacity.setMax(100);opacity.setProgress((int)Math.round(scene.boxNumber("opacity",1)*100));opacityTitle.setText("Transparență container · "+opacity.getProgress()+"% opacitate");rows.addView(opacity);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean user){if(user)opacityTitle.setText("Transparență container · "+p+"% opacitate");}
            public void onStopTrackingTouch(SeekBar s){scene.setBoxNumber("opacity",s.getProgress()/100.0);}
        });
        addRow("OK",this::closePanel);
    }

    private static final String[] EVENTS={"none","stop","move","day","night","song","weather","notification"};
    private static final String[] EVENT_LABELS={"Oricând / dezactivat","Staționare","Deplasare","Zi","Noapte","Schimbare melodie","Schimbare vreme","Notificare"};
    private void showEvents(boolean group){
        newPanel();addRow("‹",this::showLayerProperties);
        addRow(group?"Activare grup la eveniment":"Show the widget when",null);
        for(int i=0;i<EVENTS.length;i++){final String key=EVENTS[i];boolean supported=key.equals("none")||key.equals("day")||key.equals("night")||key.equals("move")||key.equals("stop")||key.equals("song")||key.equals("weather")||key.equals("notification");
            addRow(EVENT_LABELS[i]+(key.equals("notification")&&(!notificationEventEnabled()||!V11MediaAccessService.eventAvailable())?" · necesită activare":supported?"":" · semnal indisponibil"),supported?()->{if(group)scene.setGroupEvent(key);else scene.setLayerString("show",key);if(key.equals("notification")&&!notificationEventEnabled())configureNotificationEvent();else showLayerProperties();}:null);}
        addRow("Stări vehicul · sursă CANBUS de conectat",null);
        String[] parts={"Ușă față stânga","Ușă față dreapta","Ușă spate stânga","Ușă spate dreapta","Capotă","Hayon"};
        for(int p=0;p<parts.length;p++)for(int s=-1;s<=1;s++){
            final String key=NativeV11VehicleState.key(p,s);
            addRow(parts[p]+" · "+(s==1?"deschis":s==0?"închis":"necunoscut"),()->{
                if(group)scene.setGroupEvent(key);else scene.setLayerString("show",key);
                showLayerProperties();
            });
        }
    }
    private void showActions(){
        newPanel();addRow("Choose what to launch when you click on the widget",null);
        for(String action:new String[]{"Empty","Screensaver","Battery statistics","Player used","Your application","Shortcut"}){
            if(action.equals("Your application"))addRow(action,()->showInstalled(false,true));
            else if(action.equals("Shortcut"))addRow(action,this::showShortcutApps);
            else addRow(action,()->{scene.assignAction(action,"","");showLayerProperties();});
        }
        addRow("Replace an element in the widget",()->chooseLayerType(true));
        addRow("‹",this::showLayerProperties);
    }
    private void showSmartConfig(boolean existing){
        edge="right";newPanel();addRow("Smart Container · Aplicații interactive",null);
        addRow("Alege aplicația Android",()->showInstalled(existing,false));
        addRow("Aplicații OEM QF001",()->showOemApps(existing));
        addRow("Video local · în container",()->pickLocalVideo(existing));
        addRow("Hartă nativă · în container",()->chooseMapMode(existing));
        addRow("Widget Android public · în container",()->chooseAndroidWidget(existing));
        addRow("YouTube · aplicație fără link",()->assignYoutubeApp(existing));
        addRow("Adresă URL / video YouTube",()->showYoutube(existing));
        addRow("Video local: redare în container. Aplicațiile externe necesită suport OEM pentru încorporare.",null);
        addRow("Cancel",this::closePanel);refreshArrows();
    }
    private java.util.List<android.content.pm.ResolveInfo> installedApps(){
        android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER);
        java.util.List<android.content.pm.ResolveInfo> out=new java.util.ArrayList<>();
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(android.content.pm.ResolveInfo r:getPackageManager().queryIntentActivities(i,0)){
            if(r.activityInfo==null||!r.activityInfo.exported||!r.activityInfo.enabled||r.activityInfo.packageName.equals(getPackageName()))continue;
            String key=r.activityInfo.packageName+"/"+r.activityInfo.name;if(seen.add(key))out.add(r);
        }
        java.util.Collections.sort(out,(x,y)->x.loadLabel(getPackageManager()).toString().compareToIgnoreCase(y.loadLabel(getPackageManager()).toString()));return out;
    }
    private void showInstalled(boolean existing,boolean layerAction){
        edge="right";newPanel();addRow("‹ Înapoi",layerAction?this::showActions:()->showSmartConfig(existing));addRow("Aplicații instalate",null);
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Caută aplicația");search.setTextColor(Color.WHITE);search.setHintTextColor(0xffaeb9c4);rows.addView(search);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);rows.addView(list,new LinearLayout.LayoutParams(-1,-2));
        final java.util.List<android.content.pm.ResolveInfo> apps=installedApps();
        Runnable draw=()->{
            list.removeAllViews();String query=search.getText().toString().toLowerCase(java.util.Locale.ROOT);
            for(android.content.pm.ResolveInfo r:apps){
                String label=r.loadLabel(getPackageManager()).toString(),pkg=r.activityInfo.packageName,key=pkg+"/"+r.activityInfo.name;
                if(!(label+" "+pkg).toLowerCase(java.util.Locale.ROOT).contains(query))continue;
                LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);line.setBackground(glass(true));line.setPadding(dp(7),dp(5),dp(7),dp(5));
                ImageView icon=new ImageView(this);icon.setImageDrawable(r.loadIcon(getPackageManager()));line.addView(icon,new LinearLayout.LayoutParams(dp(34),dp(34)));
                TextView text=new TextView(this);text.setTextColor(Color.WHITE);text.setText(label);text.setPadding(dp(7),0,0,0);line.addView(text,new LinearLayout.LayoutParams(0,-2,1));
                line.setOnClickListener(v->{if(layerAction){scene.assignAction("Your application",key,label);showLayerProperties();}else{scene.assignSmart("androidApp",label,key,existing);closePanel();notice("Aplicație atribuită. Rulare externă disponibilă.");}});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(4);list.addView(line,lp);
            }
            if(list.getChildCount()==0){TextView empty=new TextView(this);empty.setTextColor(Color.WHITE);empty.setText("Nu există aplicații disponibile.");list.addView(empty);}
        };
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){draw.run();}public void afterTextChanged(android.text.Editable e){}});
        draw.run();refreshArrows();
    }
    private String youtubeId(String text){
        text=text.trim();if(text.matches("[A-Za-z0-9_-]{11}"))return text;
        try{android.net.Uri uri=android.net.Uri.parse(text);String host=uri.getHost(),id=null;if(!"https".equals(uri.getScheme())||host==null)return "";
            java.util.List<String> seg=uri.getPathSegments();
            if(host.equals("youtu.be")&&!seg.isEmpty())id=seg.get(0);
            else if(host.equals("youtube.com")||host.equals("www.youtube.com")||host.equals("m.youtube.com")){
                id=uri.getQueryParameter("v");if(id==null&&seg.size()>=2&&(seg.get(0).equals("shorts")||seg.get(0).equals("embed")||seg.get(0).equals("live")))id=seg.get(1);
            }
            return id!=null&&id.matches("[A-Za-z0-9_-]{11}")?id:"";
        }catch(Exception e){return "";}
    }
    private void showYoutube(boolean existing){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Link YouTube sau ID video");
        if(existing&&scene.smart()!=null&&scene.smart().optString("kind").equals("youtube"))input.setText(scene.smart().optString("target"));
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("Adresă URL / video YouTube").setMessage("Redare externă, numai în staționare.").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Aplică",null).create();
        dialog.setOnShowListener(v->dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{String id=youtubeId(input.getText().toString());if(id.isEmpty()){input.setError("Link YouTube invalid.");return;}scene.assignSmart("youtube","YouTube",id,existing);dialog.dismiss();closePanel();}));dialog.show();
    }
    private boolean notificationEventEnabled(){return getPreferences(MODE_PRIVATE).getBoolean("notificationEventEnabled",false);}
    private void configureNotificationEvent(){
        if(notificationEventEnabled()){
            new android.app.AlertDialog.Builder(this).setTitle("Eveniment Notificare").setMessage("Semnal activ numai când editorul este în prim-plan și Android a acordat acces. Nu sunt citite, identificate ori stocate notificările.").setNegativeButton("Închide",null).setNeutralButton("Permisiune Android",(d,i)->openSettings(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)).setPositiveButton("Dezactivează",(d,i)->{getPreferences(MODE_PRIVATE).edit().putBoolean("notificationEventEnabled",false).apply();V11MediaAccessService.eventEnabled(false);}).show();
        }else new android.app.AlertDialog.Builder(this).setTitle("Activezi evenimentul Notificare?").setMessage("Opțional: editorul folosește doar momentul sosirii unei notificări, timp de 3 secunde, în prim-plan. Nu citește textul, expeditorul sau aplicația și nu păstrează istoric. Android cere permisiune explicită.").setNegativeButton("Cancel",null).setPositiveButton("Activează",(d,i)->{getPreferences(MODE_PRIVATE).edit().putBoolean("notificationEventEnabled",true).apply();V11MediaAccessService.eventEnabled(true);if(!V11MediaAccessService.eventAvailable())openSettings(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);}).show();
    }
    private android.content.pm.LauncherApps shortcutHost(){
        if(android.os.Build.VERSION.SDK_INT<25)return null;
        try{android.content.pm.LauncherApps host=(android.content.pm.LauncherApps)getSystemService(LAUNCHER_APPS_SERVICE);return host!=null&&host.hasShortcutHostPermission()?host:null;}catch(RuntimeException e){return null;}
    }
    private void showShortcutApps(){
        newPanel();addRow("‹ Înapoi",this::showActions);addRow("Shortcut · aplicații",null);
        if(shortcutHost()==null){addRow("Android nu acordă acces la scurtăturile launcherului. Nu schimbăm automat aplicația Home.",null);addRow("Setări aplicație Home",()->openSettings(android.provider.Settings.ACTION_HOME_SETTINGS));return;}
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(android.content.pm.ResolveInfo info:installedApps()){
            String pkg=info.activityInfo.packageName;
            if(seen.add(pkg))addRow(info.loadLabel(getPackageManager()).toString(),()->showAppShortcuts(pkg));
        }
    }
    private void showAppShortcuts(String pkg){
        newPanel();addRow("‹ Înapoi",this::showShortcutApps);
        if(android.os.Build.VERSION.SDK_INT<25)return;
        android.content.pm.LauncherApps host=shortcutHost();if(host==null){notice("Acces Shortcut indisponibil");return;}
        try{
            android.content.pm.LauncherApps.ShortcutQuery query=new android.content.pm.LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC|android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST|android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED);
            java.util.List<android.content.pm.ShortcutInfo> list=host.getShortcuts(query,android.os.Process.myUserHandle());
            int count=0;if(list!=null)for(android.content.pm.ShortcutInfo info:list){if(!info.isEnabled())continue;count++;String label=String.valueOf(info.getShortLabel()),id=info.getId();addRow(label,()->{scene.assignAction("Shortcut",pkg+"\n"+id,label);showLayerProperties();});}
            if(count==0)addRow("Aplicația nu publică scurtături accesibile.",null);
        }catch(RuntimeException e){addRow("Scurtături indisponibile pe acest dispozitiv.",null);}
    }
    private void launchShortcut(String target){
        if(android.os.Build.VERSION.SDK_INT<25){notice("Shortcut necesită Android 7.1 sau mai nou.");return;}
        int sep=target.indexOf('\n');if(sep<=0||sep==target.length()-1){notice("Scurtătură neconfigurată.");return;}
        confirm("Deschizi scurtătura în staționare?",()->{if(!instruments.stationary()){notice("Staționare GPS neconfirmată.");return;}android.content.pm.LauncherApps host=shortcutHost();if(host==null){notice("Acces Shortcut indisponibil.");return;}try{host.startShortcut(target.substring(0,sep),target.substring(sep+1),null,null,android.os.Process.myUserHandle());}catch(RuntimeException e){notice("Scurtătura nu mai este disponibilă.");}});
    }
    private void runNativeAction(JSONObject action){
        final String kind=action.optString("kind"),type=action.optString("action","Empty"),target=action.optString("target");
        if(kind.equals("localVideo")){openLocalVideo(action);return;}
        if(kind.equals("nativeMap")){openMap(action);return;}
        if(kind.equals("androidWidget")){openAndroidWidget(action);return;}
        if(kind.equals("oemApp")||kind.equals("youtubeApp")){
            confirm("Deschizi aplicația externă în staționare?",()->{if(!instruments.stationary()){notice("Staționare GPS neconfirmată.");return;}try{android.content.Intent intent;if(kind.equals("oemApp")){android.content.ComponentName component=NativeV11OemApps.resolve(getPackageManager(),target);if(component==null){notice("Componentă OEM indisponibilă");return;}intent=new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setComponent(component);}else{intent=getPackageManager().getLaunchIntentForPackage("com.google.android.youtube");if(intent==null){notice("YouTube nu este instalat.");return;}}startActivity(intent);}catch(RuntimeException ex){notice("Aplicația nu poate fi deschisă.");}});return;
        }
        if(type.equals("V11Widget")){
            if(kind.equals("n_navigation")){openNavigation();return;}
            if(kind.equals("settings")||kind.equals("o_menu")||kind.equals("o_mic")){
                if(!instruments.stationary()){notice("Disponibil numai în staționare GPS confirmată.");return;}
                if(kind.equals("settings")){openSettings(android.provider.Settings.ACTION_SETTINGS);return;}
                if(kind.equals("o_menu")){showLaunchableApps();return;}
                try{startActivity(new android.content.Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH));}catch(RuntimeException ex){notice("Căutare vocală indisponibilă.");}return;
            }
            if((kind.equals("a_wi_fi")||kind.equals("a_bluetooth")||kind.equals("a_light"))&&!instruments.stationary()){notice("Setările sunt disponibile în staționare.");return;}
            if(kind.equals("a_wi_fi")){openSettings(android.provider.Settings.ACTION_WIFI_SETTINGS);return;}
            if(kind.equals("a_bluetooth")){openSettings(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);return;}
            if(kind.equals("a_light")){openSettings(android.provider.Settings.ACTION_DISPLAY_SETTINGS);return;}
            String command=kind.equals("p_player")?"p_play":kind;
            if(!instruments.command(command,action.optDouble("fraction",0)))notice("Comandă media indisponibilă.");
            scene.invalidate();return;
        }
        if(type.equals("Shortcut")){launchShortcut(target);return;}
        if(type.equals("Player used")){
            String pkg=instruments.activePlayer();if(pkg.isEmpty()){notice("Player indisponibil");return;}
            confirm("Deschizi playerul extern în staționare?",()->{if(!instruments.stationary()){notice("Staționare GPS neconfirmată.");return;}try{android.content.Intent intent=getPackageManager().getLaunchIntentForPackage(pkg);if(intent!=null)startActivity(intent);else notice("Playerul nu poate fi deschis.");}catch(RuntimeException ex){notice("Playerul nu poate fi deschis.");}});return;
        }
        if(kind.equals("androidApp")||kind.equals("youtube")||type.equals("Your application")){
            confirm("Deschizi aplicația externă în staționare?",()->{
                if(!instruments.stationary()){notice("Staționare GPS neconfirmată.");return;}
                try{
                    android.content.Intent intent;
                    if(kind.equals("youtube")){String id=youtubeId(target);if(id.isEmpty())return;intent=new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://www.youtube.com/watch?v="+id));}
                    else{intent=null;for(android.content.pm.ResolveInfo r:installedApps()){String key=r.activityInfo.packageName+"/"+r.activityInfo.name;if(key.equals(target)){intent=new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setClassName(r.activityInfo.packageName,r.activityInfo.name);break;}}if(intent==null){notice("Aplicația nu mai este disponibilă.");return;}}
                    startActivity(intent);
                }catch(Exception ex){notice("Aplicația nu poate fi deschisă.");}
            });return;
        }
        if(type.equals("Battery statistics")){
            android.content.Intent battery=registerReceiver(null,new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
            if(battery==null){notice("Date baterie indisponibile");return;}
            int level=battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1),scale=battery.getIntExtra(android.os.BatteryManager.EXTRA_SCALE,-1);
            String value=level>=0&&scale>0?Math.round(100f*level/scale)+"%":"Indisponibil";
            new android.app.AlertDialog.Builder(this).setTitle("Battery statistics").setMessage("Baterie dispozitiv: "+value).setPositiveButton("OK",null).show();
        }else if(type.equals("Screensaver")){
            android.app.Dialog dialog=new android.app.Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setGravity(Gravity.CENTER);content.setBackgroundColor(Color.BLACK);
            TextClock time=new TextClock(this);time.setFormat24Hour("HH:mm");time.setFormat12Hour("hh:mm");time.setTextSize(84);time.setTextColor(Color.WHITE);content.addView(time);
            TextClock date=new TextClock(this);date.setFormat24Hour("EEEE, d MMMM");date.setFormat12Hour("EEEE, d MMMM");date.setTextColor(Color.LTGRAY);date.setTextSize(22);content.addView(date);
            content.setOnClickListener(v->dialog.dismiss());dialog.setContentView(content);dialog.show();
        }
    }

    private void enableGps(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},7011);
        }else{if(gps!=null)gps.start();if(gnss!=null)gnss.start();if(weatherEnabled&&weather!=null)weather.start();}
        closePanel();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==7011){if(gps!=null)gps.start();if(gnss!=null)gnss.start();if(weatherEnabled&&weather!=null)weather.start();}
    }
    @Override protected void onResume(){super.onResume();V11MediaAccessService.eventEnabled(notificationEventEnabled());if(android.os.Build.VERSION.SDK_INT>=24){if(frameMonitor==null)frameMonitor=new NativeV11FrameMonitor(getWindow(),getWindowManager().getDefaultDisplay().getRefreshRate());frameMonitor.start();}if(scene!=null)scene.animationsActive(true);ticks.removeCallbacks(tick);ticks.post(tick);if(widgetHost!=null)widgetHost.start();if(orientation!=null)orientation.start();if(gps!=null)gps.start();if(gnss!=null)gnss.start();if(weatherEnabled&&weather!=null)weather.start();}
    @Override protected void onPause(){V11MediaAccessService.eventEnabled(false);stopVideo();stopMap();stopWidget();if(widgetHost!=null)widgetHost.stop();if(orientation!=null)orientation.stop();if(frameMonitor!=null)frameMonitor.stop();if(scene!=null)scene.animationsActive(false);ticks.removeCallbacks(tick);if(gps!=null)gps.stop();if(gnss!=null)gnss.stop();if(weather!=null)weather.stop();if(instruments!=null){instruments.clearWeather();instruments.suspend();}super.onPause();}

    private String themeName(int n){return "Theme "+new String[]{"One","Two","Three"}[Math.max(1,Math.min(3,n))-1];}
    private void showThemes(){
        newPanel();addRow("Home Screen theme",null);
        for(int n=1;n<=3;n++){final int value=n;
            addRow((scene.theme()==value?"✓ ":"")+themeName(value),()->confirm("To apply the theme?",()->{
                scene.setTheme(value);
                if(!scene.save())notice("Salvare nereușită");
                if(edge.equals("left"))showCategories();else showMainMenu();
            }));
        }
        addRow("‹",()->{if(edge.equals("left"))showCategories();else showMainMenu();});
    }

    private void openSettings(String action){try{startActivity(new android.content.Intent(action));}catch(RuntimeException e){notice("Setare indisponibilă.");}}
    private void requestMediaAccess(){new android.app.AlertDialog.Builder(this).setTitle("Acces media Android").setMessage("Android cere acces la notificări pentru a controla sesiunile media externe. Editorul nu citește și nu stochează textul notificărilor. Poți refuza sau revoca accesul oricând.").setNegativeButton("Cancel",null).setPositiveButton("Setări",(dialog,which)->openSettings(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)).show();}
    private void choosePlayer(){
        newPanel();addRow("Audio Player",null);addRow("Automat",()->{instruments.choosePlayer("");closePanel();});
        for(String pkg:instruments.players()){
            String label=pkg;try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception ignored){}
            addRow(label,()->{instruments.choosePlayer(pkg);closePanel();});
        }
        addRow("Acces media Android",this::requestMediaAccess);
    }

    private static void shapePut(JSONObject o,String k,Object v){try{o.put(k,v);}catch(JSONException e){throw new IllegalStateException(e);}}
    private void showShapeEditor(boolean create,JSONObject draft){
        newPanel();addRow("Forme BID · avansat",null);
        View sample=new View(this){@Override protected void onDraw(Canvas c){RectF r=new RectF(dp(6),dp(6),getWidth()-dp(6),getHeight()-dp(6));Path path=NativeV11Shape.outline(r,draft);NativeV11Shape.surface(c,r,draft,path,getResources().getDisplayMetrics().density);if(draft.optString("fill").equals("image")){c.save();c.clipPath(path);scene.imageStore().draw(c,r,draft.optString("imageKey"),draft.optString("fit","contain"),Math.round(draft.optInt("alpha",100)*2.55f));c.restore();}NativeV11Shape.stroke(c,draft,path,getResources().getDisplayMetrics().density);}};
        rows.addView(sample,new LinearLayout.LayoutParams(-1,dp(80)));
        String[] ids={"rect","square","round","soft","pill","left","right","top","bottom","custom"};
        String[] labels={"Dreptunghi","Pătrat","Cerc / oval","Colțuri rotunjite","Capsulă","Semirotund stânga","Semirotund dreapta","Semirotund sus","Semirotund jos","Colțuri individuale"};
        addRow("Formă · "+draft.optString("preset"),()->new android.app.AlertDialog.Builder(this).setTitle("Formă").setItems(labels,(dlg,n)->{shapePut(draft,"preset",ids[n]);showShapeEditor(create,draft);}).show());
        String[] fills={"transparent","solid","gradient","image","material"},fillNames={"Transparent","Culoare","Gradient","Imagine","Material BID"};
        addRow("Umplere · "+draft.optString("fill"),()->new android.app.AlertDialog.Builder(this).setTitle("Umplere").setItems(fillNames,(dlg,n)->{shapePut(draft,"fill",fills[n]);showShapeEditor(create,draft);}).show());
        if(draft.optString("fill").equals("material")){
            String[] idsMaterial={"glass","titanium","metal"},namesMaterial={"Sticlă fumurie","Titan negru","Metal polisat"};
            if(!draft.has("material"))shapePut(draft,"material","glass");
            addRow("Material · "+draft.optString("material"),()->new android.app.AlertDialog.Builder(this).setTitle("Material BID").setItems(namesMaterial,(dlg,n)->{shapePut(draft,"material",idsMaterial[n]);showShapeEditor(create,draft);}).show());
            shapeSlider("Intensitate reflexii (%)",100,draft.optInt("reflection",65),v->{shapePut(draft,"reflection",v);sample.invalidate();});
            shapeSlider("Rugozitate (%)",100,draft.optInt("roughness",35),v->{shapePut(draft,"roughness",v);sample.invalidate();});
            shapeSlider("Direcția luminii (°)",360,draft.optInt("lightAngle",135),v->{shapePut(draft,"lightAngle",v);sample.invalidate();});
            shapeSlider("Relief margine (%)",100,draft.optInt("depth",35),v->{shapePut(draft,"depth",v);sample.invalidate();});
            CheckBox reflectionBox=new CheckBox(this);reflectionBox.setText("Reflexie fundal static · experimental");reflectionBox.setTextColor(Color.WHITE);reflectionBox.setChecked(draft.optBoolean("wallReflection",false));rows.addView(reflectionBox);reflectionBox.setOnCheckedChangeListener((v,on)->shapePut(draft,"wallReflection",on));
            if(draft.optString("material").equals("glass")){
                CheckBox lens=new CheckBox(this);lens.setText("Lentilă optică fundal static · experimental");lens.setTextColor(Color.WHITE);lens.setChecked(draft.optBoolean("backdropLens",false));rows.addView(lens);lens.setOnCheckedChangeListener((v,on)->shapePut(draft,"backdropLens",on));
                shapeSlider("Intensitate lentilă (%)",100,draft.optInt("lensStrength",40),v->shapePut(draft,"lensStrength",v));
                addRow("Efectele de fundal se văd în scenă după Aplică.",null);
            }else shapeSlider("Microtextură metalică (%)",100,draft.optInt("microGrain",0),v->{shapePut(draft,"microGrain",v);sample.invalidate();});
            CheckBox ggx=new CheckBox(this);ggx.setText("Iluminare GGX · experimental");ggx.setTextColor(Color.WHITE);ggx.setChecked(draft.optBoolean("experimentalGGX",false));rows.addView(ggx);
            ggx.setOnCheckedChangeListener((v,on)->{shapePut(draft,"experimentalGGX",on);showShapeEditor(create,draft);});
            if(draft.optBoolean("experimentalGGX",false)){
                shapeSlider("Iluminare ambientală (%)",100,draft.optInt("ambient",25),v->{shapePut(draft,"ambient",v);sample.invalidate();});
                shapeSlider("Expunere (0–80; 40 = 0 EV)",80,draft.optInt("exposure",40),v->{shapePut(draft,"exposure",v);sample.invalidate();});
                if(draft.optString("material").equals("glass")){
                    shapeSlider("Indice optic (0–100; 1,00–2,00)",100,draft.optInt("ior",50),v->{shapePut(draft,"ior",v);sample.invalidate();});
                    shapeSlider("Absorbție optică (%)",100,draft.optInt("absorption",20),v->{shapePut(draft,"absorption",v);sample.invalidate();});
                    shapeSlider("Grosime optică (%)",100,draft.optInt("opticalDepth",50),v->{shapePut(draft,"opticalDepth",v);sample.invalidate();});
                }
            }
        }
        for(String key:new String[]{"color","color2","stroke"}){
            String label=key.equals("color")?"Culoare fundal":key.equals("color2")?"Culoare gradient":"Culoare contur";
            addRow(label+" · "+draft.optString(key),()->{EditText input=new EditText(this);input.setText(draft.optString(key));new android.app.AlertDialog.Builder(this).setTitle(label).setView(input).setNegativeButton("Cancel",null).setPositiveButton("OK",(dlg,n)->{try{Color.parseColor(input.getText().toString());shapePut(draft,key,input.getText().toString());showShapeEditor(create,draft);}catch(Exception e){notice("Culoare invalidă");}}).show();});
        }
        for(String key:new String[]{"angle","alpha","strokeWidth","strokeAlpha"}){
            int max=key.equals("angle")?360:key.equals("strokeWidth")?20:100;
            String label=key.equals("angle")?"Unghi gradient":key.equals("alpha")?"Opacitate fundal (%)":key.equals("strokeWidth")?"Grosime contur (px)":"Opacitate contur (%)";
            shapeSlider(label,max,draft.optInt(key),v->{shapePut(draft,key,v);sample.invalidate();});
        }
        if(draft.optString("preset").equals("custom")){
            String[] corners={"Stânga sus","Dreapta sus","Dreapta jos","Stânga jos"};JSONArray values=draft.optJSONArray("corners");
            for(int k=0;k<4;k++){final int index=k;shapeSlider(corners[k]+" (%)",100,values.optInt(k,20),v->{try{values.put(index,v);sample.invalidate();}catch(JSONException ex){throw new IllegalStateException(ex);}});}
        }
        for(String key:new String[]{"clip","shadow"}){
            CheckBox check=new CheckBox(this);check.setText(key.equals("clip")?"Decupează conținutul după formă":"Umbră");check.setTextColor(Color.WHITE);check.setChecked(draft.optBoolean(key));rows.addView(check);check.setOnCheckedChangeListener((v,on)->{shapePut(draft,key,on);sample.invalidate();});
        }
        addRow("Importă imagine originală",()->{importShapeDraft=draft;importShapeCreate=create;pickImage(PICK_SHAPE);});
        if(draft.optString("fill").equals("image")){
            String[] fits={"contain","cover"};
            addRow("Încadrare · "+draft.optString("fit","contain"),()->new android.app.AlertDialog.Builder(this).setTitle("Încadrare fără deformare").setItems(fits,(dlg,n)->{shapePut(draft,"fit",fits[n]);showShapeEditor(create,draft);}).show());
        }
        addRow("Revino la setările inițiale",()->showShapeEditor(create,create?NativeV11Shape.defaults():scene.shapeDraft()));
        addRow("Cancel",this::closePanel);
        addRow(create?"Creează container":"Aplică forma",()->{if(draft.optString("fill").equals("image")&&draft.optString("imageKey").isEmpty()){notice("Alege întâi imaginea.");return;}scene.applyShape(draft,create);closePanel();});
    }
    private void shapeSlider(String label,int max,int value,java.util.function.IntConsumer setter){
        TextView title=new TextView(this);title.setTextColor(Color.WHITE);title.setText(label+" · "+value);rows.addView(title);
        SeekBar slider=new SeekBar(this);slider.setMax(max);slider.setProgress(value);rows.addView(slider);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean user){if(user){setter.accept(p);title.setText(label+" · "+p);}}});
    }

    private void pickImage(int request){
        try{android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.putExtra(android.content.Intent.EXTRA_MIME_TYPES,new String[]{"image/png","image/jpeg","image/gif","image/webp","image/bmp"});startActivityForResult(intent,request);
        }catch(RuntimeException ex){notice("Selector de imagini indisponibil.");}
    }
    @Override protected void onActivityResult(int request,int result,android.content.Intent data){
        super.onActivityResult(request,result,data);
        if(widgetHost!=null&&widgetHost.result(request,result,data))return;
        if(request>=EXPORT_JSON&&request<=IMPORT_ZIP){if(result==RESULT_OK&&data!=null&&data.getData()!=null)themeFile(request,data.getData());return;}
        if(request==PICK_VIDEO){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme())){
            try{android.net.Uri uri=data.getData();getContentResolver().takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);scene.assignSmart("localVideo","Video local",uri.toString(),videoReplace);closePanel();}
            catch(RuntimeException ex){notice("Accesul persistent la video nu este disponibil.");}}return;}
        if(request!=PICK_LAYER&&request!=PICK_SHAPE&&request!=PICK_WALL&&request!=PICK_FAVORITE)return;
        if(result!=RESULT_OK||data==null||data.getData()==null){importShapeDraft=null;return;}
        try{
            String key=scene.imageStore().importImage(data.getData());
            if(request==PICK_WALL){scene.selectWallpaper("import:"+key);closePanel();}
            else if(request==PICK_SHAPE&&importShapeDraft!=null){JSONObject draft=importShapeDraft;importShapeDraft=null;shapePut(draft,"imageKey",key);shapePut(draft,"fill","image");shapePut(draft,"fit","contain");showShapeEditor(importShapeCreate,draft);}
            else if(request==PICK_FAVORITE){JSONObject item=scene.favoriteApps().optJSONObject(favoriteIconIndex);if(item!=null&&favoriteIconTarget.equals(item.optString("target"))){scene.setFavoriteIcon(favoriteIconIndex,key);showFavoriteOptions(favoriteIconIndex);}favoriteIconIndex=-1;favoriteIconTarget="";}
            else if(request==PICK_LAYER&&scene.hasSelection()){scene.assignLayerImage(key);showLayerProperties();}
        }catch(Exception ex){notice("Import nereușit: "+ex.getMessage());importShapeDraft=null;}
    }

    private void addOriginalDesign(LinearLayout cards,String preview,String name,String asset){
        View image=new View(this){private final Paint p=new Paint(3);@Override protected void onDraw(Canvas c){Bitmap b=art.original("CLP11/"+preview,true);if(b!=null)c.drawBitmap(b,null,NativeV11Images.fit(new RectF(0,0,getWidth(),getHeight()),b.getWidth(),b.getHeight(),"contain"),p);}};
        addVariantCard(cards,name,image,()->{scene.addOriginalDesign(asset,name);closePanel();});
    }
    private void showOriginalLiveWallpapers(){
        newPanel();addRow("‹",this::showWallpapers);
        addPreviewRow("Frog · WebP original","CLP11/frog",()->{scene.selectWallpaper("CLP11/livefrog");closePanel();});
        addPreviewRow("Snow · WebP original","CLP11/snow",()->{scene.selectWallpaper("CLP11/livesnow");closePanel();});
        if(android.os.Build.VERSION.SDK_INT<28)addRow("Android sub API 28: imagine statică",null);
    }

    @Override public void onTrimMemory(int level){super.onTrimMemory(level);textures.trim(level);}
    @Override public void onLowMemory(){super.onLowMemory();textures.clear();if(mapOverlay!=null)mapOverlay.lowMemory();}
    @Override protected void onDestroy(){transferDestroyed=true;transferWorker.shutdownNow();if(transferDialog!=null){transferDialog.dismiss();transferDialog=null;}stopMap();stopWidget();if(widgetHost!=null)widgetHost.close();if(orientation!=null)orientation.stop();if(weather!=null)weather.close();if(frameMonitor!=null)frameMonitor.stop();textures.clear();super.onDestroy();}

    private void showOemApps(boolean existing){
        newPanel();addRow("‹ Înapoi",()->showSmartConfig(existing));addRow("QF001 · componente din manifest",null);
        for(String[] row:NativeV11OemApps.CANDIDATES){
            boolean available=NativeV11OemApps.available(getPackageManager(),row);
            addRow(row[0]+(available?" · disponibil pentru încercare":" · indisponibil"),available?()->{scene.assignSmart("oemApp",row[0],NativeV11OemApps.component(row).flattenToString(),existing);closePanel();}:null);
        }
        addRow("Lansare externă; încorporare OEM neconfirmată.",null);
    }
    private void assignYoutubeApp(boolean existing){
        if(getPackageManager().getLaunchIntentForPackage("com.google.android.youtube")==null){notice("YouTube nu este instalat.");return;}
        scene.assignSmart("youtubeApp","YouTube","com.google.android.youtube",existing);closePanel();
    }
    private void pickLocalVideo(boolean existing){
        videoReplace=existing;
        try{startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).setType("video/*").addCategory(android.content.Intent.CATEGORY_OPENABLE).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION|android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),PICK_VIDEO);}
        catch(RuntimeException ex){notice("Selector video indisponibil.");}
    }
    private void openLocalVideo(JSONObject action){
        if(!instruments.stationary()){notice("Video permis numai cu staționare GPS confirmată.");return;}
        RectF r=scene.smartBounds(action);if(r==null||r.width()<dp(100)||r.height()<dp(80)){notice("Container prea mic sau inactiv.");return;}
        android.net.Uri uri=android.net.Uri.parse(action.optString("target"));if(!"content".equals(uri.getScheme()))return;
        closePanel();
        try{videoConfig=action;videoOverlay=new NativeV11LocalVideo(this,uri,this::stopVideo);attachSmartOverlay(videoOverlay);checkVideo();bringEditorControlsForward();}
        catch(RuntimeException ex){stopVideo();notice("Video indisponibil.");}
    }
    private void checkVideo(){
        if(videoOverlay==null)return;
        if(scene==null||instruments==null||!instruments.stationary()){stopVideo();return;}
        RectF r=scene.smartBounds(videoConfig);
        videoOverlay.setAlpha(scene.smartOpacity(videoConfig));if(r==null){stopVideo();return;}
        V11AdaptiveLayout.Box b=workspace();
        int x=b.x+Math.round(r.left),y=b.y+Math.round(r.top),w=Math.round(r.width()),h=Math.round(r.height());
        if(w<1||h<1){stopVideo();return;}
        layoutSmartOverlay(videoOverlay,videoConfig,r);
    }
    private void stopVideo(){
        if(videoOverlay!=null){videoOverlay.release();detachSmartOverlay(videoOverlay);videoOverlay=null;}
        videoConfig=null;
    }

    private void toggleWeather(){
        if(weatherEnabled){weatherEnabled=false;getPreferences(MODE_PRIVATE).edit().putBoolean("nativeWeatherEnabled",false).apply();if(weather!=null)weather.stop();instruments.clearWeather();scene.invalidate();closePanel();return;}
        new android.app.AlertDialog.Builder(this).setTitle("Meteo GPS și adresă").setMessage("În editor, poziția este transmisă serviciului Open-Meteo și geocodării Android pentru vreme și adresă. Nu se păstrează traseul. Activezi aceste servicii?").setNegativeButton("Cancel",null).setPositiveButton("Activează",(dlg,n)->{weatherEnabled=true;getPreferences(MODE_PRIVATE).edit().putBoolean("nativeWeatherEnabled",true).apply();enableGps();}).show();
    }
    private void openNavigation(){
        try{
            android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("geo:0,0?q="));
            startActivity(intent);
        }catch(RuntimeException ex){notice("Nu există o aplicație de navigație disponibilă.");}
    }

    private void chooseMapMode(boolean existing){
        String[] names={"Hartă standard","Satelit","Hibrid","Teren"},modes={"normal","satellite","hybrid","terrain"};
        new android.app.AlertDialog.Builder(this).setTitle("Hartă nativă").setItems(names,(dlg,n)->{scene.assignSmart("nativeMap",names[n],modes[n],existing);closePanel();}).setNegativeButton("Cancel",null).show();
    }
    private void openMap(JSONObject action){
        RectF r=scene.smartBounds(action);if(r==null||r.width()<dp(160)||r.height()<dp(120)){notice("Container prea mic sau inactiv.");return;}
        String reason=NativeV11Map.unavailable(this);
        if(!reason.isEmpty()){new android.app.AlertDialog.Builder(this).setTitle("Hartă în container").setMessage(reason+" Poți utiliza aplicația de navigație externă.").setPositiveButton("Navigație externă",(dlg,n)->openNavigation()).setNegativeButton("Cancel",null).show();return;}
        closePanel();
        try{mapConfig=action;mapOverlay=new NativeV11Map(this,action.optString("target","normal"),this::stopMap);attachSmartOverlay(mapOverlay);checkMap();bringEditorControlsForward();}
        catch(RuntimeException ex){stopMap();notice("Inițializarea hărții a eșuat.");}
    }
    private void checkMap(){
        if(mapOverlay==null)return;
        RectF r=scene.smartBounds(mapConfig);
        mapOverlay.setAlpha(scene.smartOpacity(mapConfig));if(r==null){stopMap();return;}
        V11AdaptiveLayout.Box b=workspace();int x=b.x+Math.round(r.left),y=b.y+Math.round(r.top),w=Math.round(r.width()),h=Math.round(r.height());
        if(w<1||h<1){stopMap();return;}
        layoutSmartOverlay(mapOverlay,mapConfig,r);
        mapOverlay.sync(instruments.position(),instruments.stationary());
    }
    private void stopMap(){if(mapOverlay!=null){mapOverlay.release();detachSmartOverlay(mapOverlay);mapOverlay=null;}mapConfig=null;}

    private void chooseAndroidWidget(boolean existing){chooseAndroidWidget(existing,null);}
    private void chooseAndroidWidget(boolean existing,String[] packages){
        if(!instruments.stationary()){notice("Configurează widgetul numai cu staționare GPS confirmată.");return;}
        newPanel();addRow("‹ Înapoi",()->showSmartConfig(existing));addRow("Widgeturi publicate de aplicații",null);
        int found=0;
        for(android.appwidget.AppWidgetProviderInfo info:widgetHost.providers()){
            if(packages!=null&&!java.util.Arrays.asList(packages).contains(info.provider.getPackageName()))continue;
            found++;
            String label=info.loadLabel(getPackageManager());
            addRow(label+" · "+info.provider.getPackageName(),()->{
                if(!instruments.stationary()){notice("Staționare neconfirmată.");return;}
                widgetHost.bind(info,(id,name)->{scene.assignSmart("androidWidget",name,Integer.toString(id),existing);closePanel();notice("Widget autorizat. Deschide-l în previzualizare.");});
            });
        }
        if(found==0)addRow("Niciun widget public compatibil detectat.",null);
        addRow("Conținutul și dimensiunile depind de furnizor. Un widget nu este aplicația completă.",null);
    }
    private void openAndroidWidget(JSONObject action){
        if(!instruments.stationary()){notice("Interacțiunea este disponibilă numai în staționare.");return;}
        RectF r=scene.smartBounds(action);if(r==null||r.width()<dp(100)||r.height()<dp(80)){notice("Container prea mic sau inactiv.");return;}
        int id;try{id=Integer.parseInt(action.optString("target"));}catch(NumberFormatException e){return;}
        android.appwidget.AppWidgetHostView child=widgetHost.view(id);if(child==null){notice("Widgetul nu mai este autorizat; configurează-l din nou.");return;}
        closePanel();
        widgetConfig=action;activeWidgetId=id;widgetOverlay=new FrameLayout(this);
        widgetOverlay.setBackgroundColor(Color.BLACK);
        widgetOverlay.addView(child,new FrameLayout.LayoutParams(-1,-1));
        Button exit=new Button(this);exit.setText("✕");exit.setContentDescription("Închide widgetul");exit.setOnClickListener(v->stopWidget());
        widgetOverlay.addView(exit,new FrameLayout.LayoutParams(dp(42),dp(40),Gravity.TOP|Gravity.RIGHT));
        attachSmartOverlay(widgetOverlay);checkWidget();bringEditorControlsForward();
    }
    private void checkWidget(){
        if(widgetOverlay==null)return;
        RectF r=scene.smartBounds(widgetConfig);
        widgetOverlay.setAlpha(scene.smartOpacity(widgetConfig));
        if(r==null||!instruments.stationary()){stopWidget();return;}
        V11AdaptiveLayout.Box b=workspace();int x=b.x+Math.round(r.left),y=b.y+Math.round(r.top),w=Math.round(r.width()),h=Math.round(r.height());
        if(w<1||h<1){stopWidget();return;}
        if(layoutSmartOverlay(widgetOverlay,widgetConfig,r))widgetHost.size(activeWidgetId,w,h);
    }
    private void stopWidget(){if(widgetOverlay!=null){detachSmartOverlay(widgetOverlay);widgetOverlay=null;}widgetConfig=null;activeWidgetId=-1;}

    private void addCatalogWidget(String id,int variant){
        if(id.equals("system")){chooseAndroidWidget(false);return;}
        scene.add(id,variant);closePanel();
        if(id.equals("image"))pickImage(PICK_LAYER);
        else if(id.equals("o_app")||id.equals("o_app_icon"))showInstalled(false,true);
        else if(id.equals("o_favorite")||id.equals("o_favorite_h"))showFavorites();
    }
    private void showLaunchableApps(){
        edge="right";newPanel();addRow("Aplicații instalate · lansare",null);
        for(android.content.pm.ResolveInfo info:installedApps()){
            String label=info.loadLabel(getPackageManager()).toString();
            addRow(label,()->{if(!instruments.stationary()){notice("Staționare neconfirmată.");return;}
                try{startActivity(new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setClassName(info.activityInfo.packageName,info.activityInfo.name));}
                catch(RuntimeException e){notice("Aplicația nu poate fi deschisă.");}});
        }
    }

    private void showFavoriteLayout(){
        newPanel();addRow("‹ Înapoi",this::showFavorites);
        for(String k:new String[]{"cols","rows","appCount"}){
            String label=k.equals("cols")?"Mesh X":k.equals("rows")?"Mesh Y":"Number of apps in the widget";
            int def=k.equals("cols")?3:k.equals("rows")?2:5,max=k.equals("appCount")?30:8;
            boxField(label,Integer.toString(scene.favoriteSetting(k,def,max)),v->{try{scene.setFavoriteSetting(k,Integer.parseInt(v.trim()));}catch(NumberFormatException e){notice("Număr invalid");}},this::showFavoriteLayout);
        }
        addRow("Screen Orientation · "+scene.layerString("orientation",scene.layerKind().equals("o_favorite_h")?"horizontal":"vertical"),()->new android.app.AlertDialog.Builder(this).setTitle("Screen Orientation").setItems(new String[]{"Horizontally","Vertical"},(d,i)->{scene.setLayerString("orientation",i==0?"horizontal":"vertical");showFavoriteLayout();}).show());
        addRow("Infinite scrolling · "+(scene.favoriteInfinite()?"Da":"Nu"),()->{scene.toggleFavoriteInfinite();showFavoriteLayout();});
        addRow("Show name · "+(scene.appShowName()?"Da":"Nu"),()->{scene.toggleAppName();showFavoriteLayout();});
        addRow("AutoCorrect icon · "+(scene.autoCorrectIcon()?"Da":"Nu"),()->{scene.toggleAutoCorrectIcon();showFavoriteLayout();});
        addRow("Bending · "+scene.layerString("bend","none"),()->new android.app.AlertDialog.Builder(this).setTitle("Bending").setItems(new String[]{"None","Left","Right"},(d,i)->{scene.setLayerString("bend",new String[]{"none","left","right"}[i]);showFavoriteLayout();}).show());
        boxField("Angle of bending · 0–60°",Double.toString(scene.layerNumber("angle",0)),v->{try{double x=Double.parseDouble(v.replace(',','.'));if(Double.isFinite(x))scene.setLayerNumber("angle",Math.max(0,Math.min(60,x)));}catch(NumberFormatException e){notice("Unghi invalid");}},this::showFavoriteLayout);
        addRow("Derulare: glisează în container în modul previzualizare.",null);
        addRow("OK",this::closePanel);
    }
    private void showAnimationSettings(){
        newPanel();addRow("‹ Înapoi",this::showLayerProperties);
        addRow("Animație · "+scene.layerString("animationMode","static"),()->new android.app.AlertDialog.Builder(this).setTitle("Animație decorativă").setItems(new String[]{"Static","Val","Puls","Frog · original V11"},(d,i)->{scene.setLayerString("animationMode",new String[]{"static","wave","pulse","frog"}[i]);showAnimationSettings();}).show());
        if(!scene.layerString("animationMode","static").equals("frog")){
            String[] keys={"animationSpeed","animationAmplitude","animationBars"},labels={"Viteză 0,25–4×","Amplitudine 0–100%","Număr bare 4–40"};double[] defaults={1,70,20},min={.25,0,4},max={4,100,40};
            for(int i=0;i<keys.length;i++){final int j=i;boxField(labels[j],Double.toString(scene.layerNumber(keys[j],defaults[j])),v->{try{double n=Double.parseDouble(v.replace(',','.'));if(Double.isFinite(n))scene.setLayerNumber(keys[j],Math.max(min[j],Math.min(max[j],n)));}catch(NumberFormatException e){notice("Valoare invalidă");}},this::showAnimationSettings);}
        }else addRow("WebP original · animație pe Android 9+; imagine statică pe versiunile mai vechi.",null);
        addRow("OK",this::closePanel);
    }
    private void showIconGallery(int index){
        Runnable back=index<0?this::showLayerProperties:()->showFavoriteOptions(index);
        newPanel();addRow("‹ Înapoi",back);addRow("total icons 19 · originale V11",null);
        for(int start=0;start<19;start+=4){
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);rows.addView(row,new LinearLayout.LayoutParams(-1,dp(54)));
            for(int j=start;j<Math.min(19,start+4);j++){final int sample=j;ImageView icon=new ImageView(this);icon.setImageBitmap(scene.sampleIcon(sample));icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setContentDescription("Icon "+(sample+1));icon.setBackground(glass(true));row.addView(icon,new LinearLayout.LayoutParams(0,-1,1));icon.setOnClickListener(v->{scene.chooseIconSample(index,sample);back.run();});}
        }
        addRow("Importă pictogramă proprie",()->{if(index<0){pickImage(PICK_LAYER);return;}JSONObject item=scene.favoriteApps().optJSONObject(index);if(item!=null){favoriteIconIndex=index;favoriteIconTarget=item.optString("target");pickImage(PICK_FAVORITE);}});
        addRow("Pictogramă originală Android",()->{scene.setFavoriteIcon(index,"");back.run();});
    }
    private void showIconGeometry(int index){
        Runnable back=index<0?this::showLayerProperties:()->showFavoriteOptions(index);
        newPanel();addRow("‹ Înapoi",back);addRow("Dimensiuni iconiță (%)",null);
        final String[] keys={"x","y","w","h"};final EditText[] fields=new EditText[4];
        for(int j=0;j<4;j++){addRow(keys[j].toUpperCase(java.util.Locale.ROOT),null);EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);e.setText(Double.toString(scene.iconNumber(index,keys[j])));rows.addView(e);fields[j]=e;}
        addRow("Reset dimensiuni",()->{String[] values={"5","5","90","90"};for(int j=0;j<4;j++)fields[j].setText(values[j]);});
        addRow("Cancel",back);
        addRow("OK",()->{try{double[] n=new double[4];for(int j=0;j<4;j++){n[j]=Double.parseDouble(fields[j].getText().toString().replace(',','.'));if(!Double.isFinite(n[j]))throw new NumberFormatException();}scene.setIconGeometry(index,n[0],n[1],n[2],n[3]);back.run();}catch(NumberFormatException e){notice("Valori invalide");}});
    }
    private void showFavoriteOptions(int index){
        JSONObject item=scene.favoriteApps().optJSONObject(index);if(item==null){showFavorites();return;}
        newPanel();addRow("‹ Înapoi",this::showFavorites);
        boxField("Rename",item.optString("actionLabel"),v->scene.renameFavorite(index,v),()->showFavoriteOptions(index));
        addRow("To change the icon · galerie",()->showIconGallery(index));
        addRow("Dimensiuni iconiță",()->showIconGeometry(index));
        addRow("Change icon · import imagine",()->{favoriteIconIndex=index;favoriteIconTarget=item.optString("target");pickImage(PICK_FAVORITE);});
        addRow("Pictogramă originală Android",()->{scene.setFavoriteIcon(index,"");showFavoriteOptions(index);});
        addRow("Change folder",()->showFavoriteFolders(index));
        addRow("Mută înainte",()->{scene.moveFavorite(index,-1);showFavorites();});
        addRow("Mută după",()->{scene.moveFavorite(index,1);showFavorites();});
        addRow("Delete · elimină din favorite",()->confirm("Elimini aplicația din favorite, fără dezinstalare?",()->{scene.removeFavorite(index);showFavorites();}));
    }
    private void showFavoriteFolders(int index){
        newPanel();addRow("‹ Înapoi",index<0?this::showFavorites:()->showFavoriteOptions(index));
        boxField("NEW FOLDER","",v->{if(!scene.addFavoriteFolder(v))notice("Nume invalid, duplicat sau limită atinsă");},()->showFavoriteFolders(index));
        JSONArray folders=scene.favoriteFolders();
        if(index<0)addRow("All folders",()->{scene.selectFavoriteFolder("");showFavorites();});
        for(int i=0;i<folders.length();i++){String name=folders.optString(i);
            if(index<0)addRow(name,()->{scene.selectFavoriteFolder(name);showFavorites();});
            else addRow((scene.inFavoriteFolder(index,name)?"✓ ":"○ ")+name,()->{scene.toggleFavoriteFolder(index,name);showFavoriteFolders(index);});
            if(folders.length()>1)addRow("✕ "+name,()->confirm("Ștergi folderul, fără a elimina aplicațiile?",()->{scene.deleteFavoriteFolder(name);showFavoriteFolders(index);}));
        }
        addRow("OK",index<0?this::showFavorites:()->showFavoriteOptions(index));
    }
    private void showFavorites(){
        edge="right";newPanel();addRow("‹ Înapoi",this::showLayerProperties);addRow("Favorite · maximum 30 aplicații",null);
        addRow("Configurare grilă / derulare",this::showFavoriteLayout);
        addRow("Active favorite folder · "+scene.layerString("activeFolder","All folders"),()->showFavoriteFolders(-1));
        JSONArray list=scene.favoriteApps();
        for(int n=0;n<list.length();n++){final int index=n;JSONObject item=list.optJSONObject(n);if(item!=null)addRow(item.optString("actionLabel"),()->showFavoriteOptions(index));}
        addRow("＋ Adaugă aplicație",()->{newPanel();addRow("‹ Înapoi",this::showFavorites);for(android.content.pm.ResolveInfo info:installedApps()){
            String label=info.loadLabel(getPackageManager()).toString(),target=info.activityInfo.packageName+"/"+info.activityInfo.name;
            addRow(label,()->{if(!scene.addFavorite(target,label))notice("Aplicație deja adăugată sau limită atinsă.");showFavorites();});
        }});
    }

    private static String limitation(String id){
        switch(id){
            case "boost":return "Furnizorul Boost original nu este identificat. Nu se închid procese sau aplicații și nu se simulează optimizarea RAM.";
            case "visualizer":case "visualizer2":return "Sesiunea audio a playerului extern nu este disponibilă prin interfața media folosită. Nu capturăm microfonul sau mixul audio general.";
            case "n_navi_help":return "Nu este disponibil un flux public verificat pentru indicații de navigație. Poți alege un widget public al aplicației de navigație.";
            case "n_radar_help":return "Nu este disponibil un furnizor verificat pentru alerte radar. Poți alege un widget public al unei aplicații instalate, dacă există.";
            case "o_info":return "Notificările generale nu sunt citite, pentru protejarea mesajelor și conversațiilor private.";
            default:return "Funcția nu este încă portată.";
        }
    }
    private void showCapabilityDiagnostics(){
        newPanel();addRow("Funcții cu furnizor indisponibil",null);
        String[] ids={"boost","visualizer","visualizer2","n_navi_help","n_radar_help","o_info"};
        String[] names={"Boost","Visualization","Visualization 2","Notificări navigație","Notificări radar","Notifications"};
        for(int n=0;n<ids.length;n++){final String id=ids[n],label=names[n];addRow(label,()->showUnavailableWidget(id,label));}
        addRow("‹ Înapoi",this::showMainMenu);
    }
    private void showUnavailableWidget(String id,String label){
        android.app.AlertDialog.Builder dialog=new android.app.AlertDialog.Builder(this).setTitle(label).setMessage(limitation(id)).setNegativeButton("Închide",null);
        if(id.equals("boost"))dialog.setPositiveButton("Stare RAM", (dlg,n)->showMemoryStatus());
        else if(id.equals("n_navi_help"))dialog.setPositiveButton("Widget navigație",(dlg,n)->chooseAndroidWidget(false,new String[]{"com.google.android.apps.maps","com.waze","ru.yandex.yandexnavi","ru.dublgis.dgismobile"}));
        else if(id.equals("n_radar_help")||id.equals("visualizer")||id.equals("visualizer2"))dialog.setPositiveButton("Widget public alternativ",(dlg,n)->chooseAndroidWidget(false));
        else if(id.equals("o_info"))dialog.setPositiveButton("Diagnostic sistem",(dlg,n)->showMemoryStatus());
        dialog.show();
    }
    private void showMemoryStatus(){
        android.app.ActivityManager manager=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);
        if(manager==null){notice("Stare RAM indisponibilă.");return;}
        android.app.ActivityManager.MemoryInfo info=new android.app.ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        String status=info.totalMem>0?String.format(java.util.Locale.ROOT,"RAM disponibilă: %.0f MiB / %.0f MiB\nMemorie redusă: %s",info.availMem/1048576.0,info.totalMem/1048576.0,info.lowMemory?"Da":"Nu"):"RAM indisponibilă";
        new android.app.AlertDialog.Builder(this).setTitle("Stare RAM · doar informare").setMessage(status).setPositiveButton("OK",null).show();
    }

    private void pickTheme(int code){
        boolean export=code==EXPORT_JSON||code==EXPORT_ZIP,zip=code==EXPORT_ZIP||code==IMPORT_ZIP;
        try{
            android.content.Intent intent=new android.content.Intent(export?android.content.Intent.ACTION_CREATE_DOCUMENT:android.content.Intent.ACTION_OPEN_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE).setType(zip?"application/zip":"application/json");
            if(export)intent.putExtra(android.content.Intent.EXTRA_TITLE,zip?"DJ88-theme.zip":"DJ88-theme.json");
            startActivityForResult(intent,code);
        }catch(RuntimeException ex){notice("Selector temă indisponibil.");}
    }
    private void themeFile(int code,android.net.Uri uri){
        if(!"content".equals(uri.getScheme())){notice("Document indisponibil.");return;}
        if(transferBusy||transferDestroyed||scene==null)return;
        final boolean export=code==EXPORT_JSON||code==EXPORT_ZIP,zip=code==EXPORT_ZIP||code==IMPORT_ZIP;
        final String raw;
        try{raw=export?scene.exportTheme():null;}catch(RuntimeException ex){notice("Temă invalidă.");return;}
        final NativeV11Images store=scene.imageStore();
        closePanel();
        transferBusy=true;
        transferDialog=new android.app.AlertDialog.Builder(this).setTitle(export?"Export temă":"Import temă").setMessage("Verificarea integrității și transferul fișierelor…").setCancelable(false).create();
        transferDialog.show();
        transferWorker.execute(()->{
            JSONObject candidate=null;String error=null;File staged=null;
            try{
                if(export){
                    // Validate and build the package privately before touching the destination.
                    staged=File.createTempFile("v11-theme-",".tmp",getCacheDir());
                    try(OutputStream out=new FileOutputStream(staged)){
                        if(zip)NativeV11ThemePackage.exportZip(out,raw,store);else NativeV11ThemePackage.exportJson(out,raw);
                    }
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Transfer întrerupt");
                    try(InputStream in=new FileInputStream(staged);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Document indisponibil");
                        NativeV11ThemePackage.copy(in,out,105_000_000L);
                    }
                }else{
                    try(InputStream in=getContentResolver().openInputStream(uri)){
                        if(in==null)throw new IOException("Document indisponibil");
                        candidate=zip?NativeV11ThemePackage.importZip(in,store):NativeV11ThemePackage.importJson(in,store);
                    }
                }
            }catch(Exception ex){error=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();}
            finally{if(staged!=null)staged.delete();}
            final JSONObject result=candidate;final String failure=error;
            runOnUiThread(()->{
                if(transferDestroyed||isFinishing()||isDestroyed())return;
                transferBusy=false;if(transferDialog!=null){transferDialog.dismiss();transferDialog=null;}
                if(failure!=null){notice("Transfer temă nereușit: "+failure);return;}
                if(export){notice(zip?"Pachet exportat.":"JSON exportat, fără fișiere imagine.");return;}
                if(result!=null)confirm("Încarci tema în editor? Salvarea anterioară rămâne intactă. Widgeturile Android și video locale trebuie reasociate.",()->{if(scene.importTheme(result)){notice("Temă importată. Salvează când este verificată.");closePanel();}else notice("Temă invalidă.");});
            });
        });
    }
}
