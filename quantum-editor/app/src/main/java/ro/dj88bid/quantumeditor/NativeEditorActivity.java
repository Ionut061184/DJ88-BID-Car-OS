package ro.dj88bid.quantumeditor;
import android.app.*;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class NativeEditorActivity extends Activity {
 private NativeCanvas canvas;
 private FrameLayout root;
 private LinearLayout panel;
 private Button left,right,bottom;
 private int edge=0;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){
 super.onCreate(b);
 root=new FrameLayout(this);root.setBackgroundColor(Color.rgb(20,25,32));
 canvas=new NativeCanvas(this);root.addView(canvas,new FrameLayout.LayoutParams(-1,-1));
 left=arrow("›",Gravity.LEFT|Gravity.CENTER_VERTICAL,1);
 right=arrow("‹",Gravity.RIGHT|Gravity.CENTER_VERTICAL,2);
 bottom=arrow("⌃",Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,3);
 setContentView(root);fullscreen();
 }
 private void fullscreen(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)fullscreen();}
 private Button arrow(String text,int gravity,int id){
 Button b=new Button(this);b.setText(text);b.setTextColor(Color.LTGRAY);b.setTextSize(24);b.setPadding(0,0,0,0);b.setBackgroundColor(Color.TRANSPARENT);b.setContentDescription("Meniu "+id);
 root.addView(b,new FrameLayout.LayoutParams(dp(48),dp(48),gravity));b.setOnClickListener(v->toggle(id));return b;
 }
 private void closePanel(){if(panel!=null){root.removeView(panel);panel=null;}edge=0;left.setText("›");right.setText("‹");bottom.setText("⌃");}
 private void toggle(int id){
 if(edge==id){closePanel();return;}closePanel();edge=id;
 panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(8),dp(8),dp(8),dp(8));panel.setBackgroundColor(0xe6222933);
 int width=Math.min(dp(280),Math.max(dp(120),root.getWidth()-dp(48)));
 FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(width,-2,id==1?Gravity.LEFT|Gravity.CENTER_VERTICAL:id==2?Gravity.RIGHT|Gravity.CENTER_VERTICAL:Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
 if(id==1){lp.leftMargin=dp(48);left.setText("‹");}else if(id==2){lp.rightMargin=dp(48);right.setText("›");}else{lp.bottomMargin=dp(48);bottom.setText("⌄");}
 root.addView(panel,lp);
 action("Container standard",()->canvas.addItem("container"));
 action("Smart Container",()->pickApp());
 action("Mod editare",()->canvas.setInteractive(false));
 action("Mod interactiv (experimental)",()->canvas.setInteractive(true));
 }
 private void action(String name,Runnable r){Button b=new Button(this);b.setText(name);panel.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->{closePanel();r.run();});}
 private void pickApp(){
 List<ResolveInfo> apps=new ArrayList<>(getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
 apps.removeIf(a->!a.activityInfo.exported||a.activityInfo.packageName.equals(getPackageName()));
 apps.sort(Comparator.comparing(a->a.loadLabel(getPackageManager()).toString(),String.CASE_INSENSITIVE_ORDER));
 String[] names=new String[apps.size()];for(int i=0;i<names.length;i++)names[i]=apps.get(i).loadLabel(getPackageManager()).toString();
 new AlertDialog.Builder(this).setTitle("Aplicații instalate").setItems(names,(d,i)->{canvas.addItem("smart:"+apps.get(i).activityInfo.packageName+"/"+apps.get(i).activityInfo.name);Toast.makeText(this,"Aplicație atribuită; integrarea în container nu este încă disponibilă.",Toast.LENGTH_LONG).show();}).setNegativeButton("Renunță",null).show();
 }
}
