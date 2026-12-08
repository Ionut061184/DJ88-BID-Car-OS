package ro.dj88bid.car;
import android.content.Context;
import android.graphics.*;
import android.location.Location;
import android.util.LruCache;
import org.json.*;
import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.nio.charset.StandardCharsets;
final class NativeV11Instruments {
 private final Context ctx;
 private JSONObject index,layouts,gauges;
 private Location fix;
 private long stableSince=-1;
 private final Paint p=new Paint(3);
 private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(20*1024*1024){protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 NativeV11Instruments(Context c){ctx=c;index=read("instrument-index.json");layouts=read("instrument-layouts.json");gauges=read("instrument-gauge.json");}
 static boolean supports(String k){return Arrays.asList("d_analog_clock","d_clock","d_data","s_analog_speed","s_speed","speedometer","speed_fon","n_altitude","n_compass").contains(k);}
 void setFix(Location l){fix=l;if(l==null||l.getSpeed()>.3f)stableSince=-1;else if(stableSince<0)stableSince=android.os.SystemClock.elapsedRealtime();}
 boolean moving(){return fix!=null&&fix.getSpeed()>1f;}
 boolean stationary(){return fix!=null&&stableSince>=0&&android.os.SystemClock.elapsedRealtime()-stableSince>=3000;}
 private JSONObject read(String name){try(InputStream in=ctx.getAssets().open("v11_native/"+name)){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)o.write(b,0,n);return new JSONObject(new String(o.toByteArray(),StandardCharsets.UTF_8));}catch(Exception e){return new JSONObject();}}
 private Bitmap bitmap(String key){String name=index.optString(key);if(name.isEmpty()&&key.startsWith("icons/")){JSONObject originals=read("original-assets.json");name=originals.optString("CLP11/"+key.substring(6));}if(name.isEmpty()||name.endsWith(".svg"))return null;Bitmap b=cache.get(name);if(b!=null)return b;try(InputStream in=ctx.getAssets().open("v11_native/"+name)){b=BitmapFactory.decodeStream(in);if(b!=null)cache.put(name,b);return b;}catch(IOException e){return null;}}
 private JSONArray sourceImages(String id,int theme,int v){JSONObject l=layouts.optJSONObject(theme+":"+id+":"+v);return l==null?null:l.optJSONArray("images");}
 boolean hasSourceArtwork(String id,int theme,int v){JSONArray a=sourceImages(id,theme,v);if(a==null)return false;for(int k=0;k<a.length();k++){JSONObject x=a.optJSONObject(k);if(x!=null&&bitmap("icons/"+x.optString("name"))!=null)return true;}return false;}
 void drawSourcePreview(Canvas c,RectF r,String id,int theme,int v){
  JSONArray a=sourceImages(id,theme,v);if(a==null)return;
  if(id.equals("d_analog_clock")){for(String tag:new String[]{"analog_face","analog_circle","analog_hours","analog_min","analog_sec"})image(c,r,"icons/"+ref(id,theme,v,tag),0);return;}
  if(id.equals("s_analog_speed")){image(c,r,"icons/"+ref(id,theme,v,"km_speed"),0);image(c,r,"icons/"+ref(id,theme,v,"strelka_speed"),0);return;}
  if(id.equals("n_compass")&&v==0){image(c,r,"icons/"+ref(id,theme,v,"face_compass"),0);image(c,r,"icons/"+ref(id,theme,v,"strelka_compass"),0);return;}
  if(id.equals("a_battery")){image(c,r,"icons/"+ref(id,theme,v,"image100"),0);return;}
  if(id.equals("a_bluetooth")){image(c,r,"icons/"+ref(id,theme,v,"bluetooth_off"),0);return;}
  if(id.equals("a_wi_fi")){image(c,r,"icons/"+ref(id,theme,v,"wifi_off"),0);return;}
  for(int k=0;k<a.length();k++){JSONObject x=a.optJSONObject(k);if(x!=null&&bitmap("icons/"+x.optString("name"))!=null){image(c,r,"icons/"+x.optString("name"),0);return;}}
 }
 private String ref(String id,int theme,int v,String tag){JSONObject layout=layouts.optJSONObject(theme+":"+id+":"+v);JSONArray a=layout==null?null:layout.optJSONArray("images");if(a!=null)for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);if(x!=null&&tag.equals(x.optString("tag"))){String n=x.optString("name");return n.equals("theme2sek_x")?"analog_clock_sec1":n;}}return "";}
 private void image(Canvas c,RectF r,String key,float angle){Bitmap b=bitmap(key);if(b==null)return;float scale=Math.min(r.width()/b.getWidth(),r.height()/b.getHeight());float w=b.getWidth()*scale,h=b.getHeight()*scale;RectF dst=new RectF(r.centerX()-w/2,r.centerY()-h/2,r.centerX()+w/2,r.centerY()+h/2);c.save();c.rotate(angle,r.centerX(),r.centerY());p.setColor(Color.WHITE);p.setAlpha(255);c.drawBitmap(b,null,dst,p);c.restore();}
 private void text(Canvas c,RectF r,String t,int color,float size){p.setColor(color);p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.DEFAULT);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(8,r.height()*size));while(p.measureText(t)>r.width()*.96f&&p.getTextSize()>8)p.setTextSize(p.getTextSize()-1);c.drawText(t,r.centerX(),r.centerY()-(p.ascent()+p.descent())/2,p);}
 void draw(Canvas c,RectF r,String id,int theme,int v,int color){
 if(r.width()<1||r.height()<1)return;c.save();c.clipRect(r);Calendar now=Calendar.getInstance();float kmh=fix==null?Float.NaN:fix.getSpeed()*3.6f;
 switch(id){
 case "d_clock":text(c,r,new SimpleDateFormat("H:mm",new Locale("ro","RO")).format(now.getTime()),color,.55f);break;
 case "d_data":text(c,r,new SimpleDateFormat("EEE, dd",new Locale("ro","RO")).format(now.getTime()),color,.40f);break;
 case "d_analog_clock":
 image(c,r,"icons/"+ref(id,theme,v,"analog_face"),0);
 image(c,r,"icons/"+ref(id,theme,v,"analog_hours"),30*(now.get(Calendar.HOUR)+now.get(Calendar.MINUTE)/60f));
 image(c,r,"icons/"+ref(id,theme,v,"analog_min"),6*(now.get(Calendar.MINUTE)+now.get(Calendar.SECOND)/60f));
 image(c,r,"icons/"+ref(id,theme,v,"analog_sec"),6*now.get(Calendar.SECOND));
 float a=Math.min(r.width(),r.height())*.03f;image(c,new RectF(r.centerX()-a,r.centerY()-a,r.centerX()+a,r.centerY()+a),"icons/"+ref(id,theme,v,"analog_circle"),0);break;
 case "s_analog_speed":{
 image(c,r,"icons/"+ref(id,theme,v,"km_speed"),0);JSONArray g=gauges.optJSONArray(theme+":"+v);if(g!=null&&!Float.isNaN(kmh)){float low=(float)g.optDouble(0),high=(float)g.optDouble(1),max=(float)g.optDouble(2);image(c,r,"icons/"+ref(id,theme,v,"strelka_speed"),low+(high-low)*Math.min(1,Math.max(0,kmh/max)));}break;}
 case "speedometer":if(!Float.isNaN(kmh)){int best=0;float err=Float.MAX_VALUE;Iterator<String> it=index.keys();while(it.hasNext()){String k=it.next();if(!k.startsWith("frames/"))continue;try{int n=Integer.parseInt(k.substring(7));if(Math.abs(n-kmh)<err){err=Math.abs(n-kmh);best=n;}}catch(Exception ignored){}}image(c,r,"frames/"+best,0);}break;
 case "speed_fon":image(c,r,"icons/speed_fon",0);break;
 case "s_speed":text(c,r,Float.isNaN(kmh)?"—":Integer.toString(Math.round(kmh)),color,.58f);break;
 case "n_altitude":text(c,r,fix!=null&&fix.hasAltitude()?Math.round(fix.getAltitude())+" m":"—",color,.4f);break;
 case "n_compass":if(v==0){image(c,r,"icons/"+ref(id,theme,v,"face_compass"),0);if(fix!=null&&fix.hasBearing())image(c,r,"icons/"+ref(id,theme,v,"strelka_compass"),fix.getBearing());}else text(c,r,fix!=null&&fix.hasBearing()?new String[]{"N","NE","E","SE","S","SW","W","NW"}[Math.round(fix.getBearing()/45)%8]:"—",color,.4f);break;
 }
 if((id.equals("s_analog_speed")||id.equals("speedometer"))&&Float.isNaN(kmh))text(c,new RectF(r.left,r.bottom-r.height()*.22f,r.right,r.bottom),"GPS —",color,.55f);
 c.restore();
 }
}
