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
 private JSONObject index,layouts,gauges,originals;
 private Location fix;
 private float deviceHeading=Float.NaN,pitch=Float.NaN,roll=Float.NaN;
 private long orientationAt;
 private int tiltRotation(){android.view.WindowManager wm=(android.view.WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE);return wm==null?0:wm.getDefaultDisplay().getRotation();}
 private android.content.SharedPreferences tiltPrefs(){return ctx.getSharedPreferences("v11_tilt_calibration",Context.MODE_PRIVATE);}
 boolean calibrateTilt(){if(!stationary()||!orientationFresh()||!Float.isFinite(pitch)||!Float.isFinite(roll))return false;int r=tiltRotation();return tiltPrefs().edit().putFloat("pitch"+r,pitch).putFloat("roll"+r,roll).commit();}
 void resetTilt(){tiltPrefs().edit().clear().apply();}
 private boolean tiltCalibrated(){int r=tiltRotation();return tiltPrefs().contains("pitch"+r)&&tiltPrefs().contains("roll"+r);}
 private double correctedTilt(float value,String axis){return tiltCalibrated()?V11Tilt.relative(value,tiltPrefs().getFloat(axis+tiltRotation(),0)):value;}
 void setOrientation(float h,float p,float r){deviceHeading=h;pitch=p;roll=r;orientationAt=android.os.SystemClock.elapsedRealtime();}
 private boolean orientationFresh(){return orientationAt>0&&android.os.SystemClock.elapsedRealtime()-orientationAt<=3000;}
 Location position(){return freshFix()?new Location(fix):null;}
 private float heading(){return freshFix()&&fix.hasBearing()&&fix.getSpeed()>1f?fix.getBearing():orientationFresh()?deviceHeading:Float.NaN;}
 private String headingText(){float h=heading();if(!Float.isFinite(h))return "—";String origin=freshFix()&&fix.hasBearing()&&fix.getSpeed()>1f?"GPS":"MAG";return new String[]{"N","NE","E","SE","S","SW","W","NW"}[Math.round(h/45)%8]+" · "+origin;}
 private JSONObject weather=new JSONObject();
 private long weatherAt,weatherEventUntil,satelliteAt;
 private int satellites=-1,usedSatellites=-1;
 void setWeather(JSONObject data){int old=weather.optInt("code",-1);boolean previous=weather.optBoolean("fresh");weather=data;weatherAt=android.os.SystemClock.elapsedRealtime();if(previous&&data.optBoolean("fresh")&&old>=0&&old!=data.optInt("code",-1))weatherEventUntil=weatherAt+3000;}
 void clearWeather(){weather=new JSONObject();weatherAt=0;weatherEventUntil=0;}
 void setSatellites(int total,int used){satellites=total;usedSatellites=used;satelliteAt=android.os.SystemClock.elapsedRealtime();}
 boolean weatherChanged(){return weatherFresh()&&android.os.SystemClock.elapsedRealtime()<weatherEventUntil;}
 private boolean weatherFresh(){return weather.optBoolean("fresh")&&weatherAt>0&&android.os.SystemClock.elapsedRealtime()-weatherAt<=900000;}
 private String weatherText(String key){return weather.isNull(key)?"":weather.optString(key,"");}
 private String temperature(){double value=weather.optDouble("temperature",Double.NaN);return Double.isFinite(value)?Math.round(value)+" °C"+(weatherFresh()?"":" *"):"—";}
 private String condition(){int code=weather.optInt("code",-1);if(code<0)return "Meteo indisponibil";if(code==0)return "Senin";if(code<=3)return "Nori";if(code==45||code==48)return "Ceață";if(code>=95)return "Furtună";if(code>=71&&code<=77||code==85||code==86)return "Ninsoare";return "Precipitații";}
 private final V11AndroidMedia media;
 private final V11AndroidSystem system;
 private double cpuTemperature=Double.NaN;
 private long cpuAt;
 private final V11TripMetrics trip=new V11TripMetrics();
 private final V11SpeedSamples speedSamples=new V11SpeedSamples();
 private V11MediaSnapshot playback=V11MediaSnapshot.unavailable(false);
 private V11SystemSnapshot sys;
 private Bitmap cover;
 private String lastTrack="";
 private long nextCoverRetry;
 private long songEventUntil;
 private long stableSince=-1;
 private final Paint p=new Paint(3);
 private final NativeV11TextureCache cache;
 NativeV11Instruments(Context c,NativeV11TextureCache cache){ctx=c;this.cache=cache;originals=read("original-assets.json");media=new V11AndroidMedia(c);system=new V11AndroidSystem(c);sys=new V11SystemSnapshot(null,null,-1,-1,-1,-1,-1);index=read("instrument-index.json");layouts=read("instrument-layouts.json");gauges=read("instrument-gauge.json");}
 private static final Set<String> SUPPORTED=new HashSet<>(Arrays.asList("d_analog_clock","d_clock","d_data","s_analog_speed","s_speed","speedometer","speed_fon","n_altitude","n_compass","n_navigation","n_address","n_sputnik","n_inclinometr","o_app","o_app_icon","settings","o_menu","o_mic","o_movement","o_favorite","o_favorite_h","o_car","a_cput","w_weather","sys_weather",
 "p_prew","p_play","p_next","p_album","p_album_tv","p_song_tv","p_progress","p_time_start_tv","p_vol_min","p_vol_max","p_player",
 "s_diagram","c_0_60_time","c_0_100_time","c_0_150_time","c_1_4_time","c_average_speed","c_odometr","c_speed_max","c_time_all","c_time_stop","c_time_work","a_bluetooth","a_wi_fi","a_battery","a_light"));
 static boolean supports(String k){return SUPPORTED.contains(k);}
 void poll(){
  playback=media.snapshot();sys=system.snapshot();
  long sampleTime=android.os.SystemClock.elapsedRealtime();if(cpuAt==0||sampleTime-cpuAt>=10000){try{cpuTemperature=NativeV11CpuTemperature.read();}catch(RuntimeException e){cpuTemperature=Double.NaN;}cpuAt=sampleTime;}
  String track=playback.available?playback.artist+"\n"+playback.title:"";
  if(!lastTrack.isEmpty()&&!track.isEmpty()&&!track.equals(lastTrack))songEventUntil=android.os.SystemClock.elapsedRealtime()+3000;
  long now=android.os.SystemClock.elapsedRealtime();if(!track.equals(lastTrack)||(cover==null&&playback.available&&now>=nextCoverRetry)){cover=playback.available?media.cover():null;nextCoverRetry=now+10000;}
  lastTrack=track;
 }
 void suspend(){setFix(null);playback=V11MediaSnapshot.unavailable(false);cover=null;lastTrack="";nextCoverRetry=0;songEventUntil=0;}
 void choosePlayer(String pkg){media.choosePackage(pkg);lastTrack="";nextCoverRetry=0;cover=null;poll();}
 List<String> players(){return media.playerPackages();}
 String activePlayer(){return media.activePackage();}
 boolean songChanged(){return playback.available&&android.os.SystemClock.elapsedRealtime()<songEventUntil;}
 void resetTrip(){trip.reset();speedSamples.reset();}
 boolean command(String id,double fraction){boolean ok=id.equals("p_vol_min")||id.equals("p_vol_max")?media.volume(id):media.command(id,fraction);poll();return ok;}
 static boolean clickable(String id){return Arrays.asList("n_navigation","settings","o_menu","o_mic","p_prew","p_play","p_next","p_progress","p_vol_min","p_vol_max","p_player","a_bluetooth","a_wi_fi","a_light").contains(id);}

 void setFix(Location l){fix=l;if(l==null){trip.invalidateFix();speedSamples.invalidate();}else{long stamp=l.getElapsedRealtimeNanos()/1000000L;trip.accept(stamp,l.getSpeed());speedSamples.accept(stamp,l.getSpeed());}if(l==null||l.getSpeed()>.3f)stableSince=-1;else if(stableSince<0)stableSince=android.os.SystemClock.elapsedRealtime();}
 private boolean freshFix(){if(fix==null)return false;long age=android.os.SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos();return age>=0&&age<=4000000000L;}
 boolean moving(){return freshFix()&&fix.getSpeed()>1f;}
 boolean stationary(){return freshFix()&&fix.getSpeed()<=.3f&&stableSince>=0&&android.os.SystemClock.elapsedRealtime()-stableSince>=3000;}
 private JSONObject read(String name){try(InputStream in=ctx.getAssets().open("v11_native/"+name)){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)o.write(b,0,n);return new JSONObject(new String(o.toByteArray(),StandardCharsets.UTF_8));}catch(Exception e){return new JSONObject();}}
 private Bitmap bitmap(String key){String name=index.optString(key);if(name.isEmpty()&&key.startsWith("icons/"))name=originals.optString("CLP11/"+key.substring(6));return cache.asset(ctx,name);}
 private JSONArray sourceImages(String id,int theme,int v){JSONObject l=layouts.optJSONObject(theme+":"+id+":"+v);return l==null?null:l.optJSONArray("images");}
 boolean hasSourceArtwork(String id,int theme,int v){if(id.equals("n_navigation"))return bitmap("icons/map")!=null;JSONArray a=sourceImages(id,theme,v);if(a==null)return false;for(int k=0;k<a.length();k++){JSONObject x=a.optJSONObject(k);if(x!=null&&bitmap("icons/"+x.optString("name"))!=null)return true;}return false;}
 void drawSourcePreview(Canvas c,RectF r,String id,int theme,int v){
  if(id.equals("n_navigation")){image(c,r,"icons/map",0);return;}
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
 private final android.util.LruCache<String,android.graphics.drawable.Drawable> appIcons=new android.util.LruCache<>(32);
 android.graphics.drawable.Drawable appIcon(String target){
  android.graphics.drawable.Drawable icon=appIcons.get(target);
  if(icon==null&&!target.isEmpty())try{android.content.ComponentName name=android.content.ComponentName.unflattenFromString(target);if(name!=null){icon=ctx.getPackageManager().getActivityIcon(name);appIcons.put(target,icon);}}catch(Exception ignored){}
  return icon;
 }
 void drawApp(Canvas c,RectF r,String target,String label,boolean iconOnly,int color){
  android.graphics.drawable.Drawable icon=appIcon(target);
  if(icon==null){text(c,r,target.isEmpty()?"Alege aplicația":"Aplicație indisponibilă",color,.34f);return;}
  float size=Math.min(r.width(),r.height()*(iconOnly?.9f:.68f));float cy=iconOnly?r.centerY():r.top+r.height()*.35f;
  icon.setBounds(Math.round(r.centerX()-size/2),Math.round(cy-size/2),Math.round(r.centerX()+size/2),Math.round(cy+size/2));icon.draw(c);
  if(!iconOnly)text(c,new RectF(r.left,r.top+r.height()*.7f,r.right,r.bottom),label.isEmpty()?"Aplicație":label,color,.65f);
 }
 private void text(Canvas c,RectF r,String t,int color,float size){p.setColor(color);p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.DEFAULT);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.max(8,r.height()*size));while(p.measureText(t)>r.width()*.96f&&p.getTextSize()>8)p.setTextSize(p.getTextSize()-1);c.drawText(t,r.centerX(),r.centerY()-(p.ascent()+p.descent())/2,p);}
 void draw(Canvas c,RectF r,String id,int theme,int v,int color){
 if(fix!=null&&!freshFix())setFix(null);
 if(r.width()<1||r.height()<1)return;c.save();c.clipRect(r);Calendar now=Calendar.getInstance();float kmh=fix==null?Float.NaN:fix.getSpeed()*3.6f;
 switch(id){
 case "p_prew":case "p_play":case "p_next":case "p_vol_min":case "p_vol_max":{
  String tag=id.equals("p_play")?(playback.playing?"pause":"play"):"";
  String name=tag.isEmpty()?"":ref(id,theme,v,tag);
  if(name.isEmpty()&&id.equals("p_play"))name=ref(id,theme,v,playback.playing?"p_pause":"p_play");
  if(!name.isEmpty()&&bitmap("icons/"+name)!=null)image(c,r,"icons/"+name,0);
  else if(id.equals("p_play"))text(c,r,playback.playing?"Ⅱ":"▶",color,.6f);
  else if(hasSourceArtwork(id,theme,v))drawSourcePreview(c,r,id,theme,v);
  else text(c,r,id.equals("p_prew")?"⏮":id.equals("p_next")?"⏭":id.equals("p_vol_min")?"−":"+",color,.6f);
  break;}
 case "p_album":
  if(cover!=null){float scale=Math.min(r.width()/cover.getWidth(),r.height()/cover.getHeight());float bw=cover.getWidth()*scale,bh=cover.getHeight()*scale;p.setColor(Color.WHITE);p.setAlpha(255);c.drawBitmap(cover,null,new RectF(r.centerX()-bw/2,r.centerY()-bh/2,r.centerX()+bw/2,r.centerY()+bh/2),p);}
  else if(hasSourceArtwork(id,theme,v))drawSourcePreview(c,r,id,theme,v);else text(c,r,"—",color,.4f);break;
 case "p_album_tv":text(c,r,playback.artist.isEmpty()?"—":playback.artist,color,.45f);break;
 case "p_song_tv":text(c,r,playback.title.isEmpty()?"—":playback.title,color,.45f);break;
 case "p_time_start_tv":text(c,r,V11SystemSnapshot.mediaTime(playback.position),color,.5f);break;
 case "p_progress":{
  double progress=playback.progress();if(Double.isNaN(progress)){text(c,r,"—",color,.4f);break;}
  p.setStyle(Paint.Style.FILL);p.setColor(0x665c6973);float h=Math.max(2,r.height()*.14f),y=r.centerY()-h/2;
  c.drawRoundRect(new RectF(r.left,y,r.right,y+h),h/2,h/2,p);p.setColor(color);c.drawRoundRect(new RectF(r.left,y,r.left+(float)(r.width()*progress),y+h),h/2,h/2,p);break;}
 case "p_player":text(c,new RectF(r.left,r.top,r.right,r.top+r.height()*.45f),playback.title.isEmpty()?"Audio Player":playback.title,color,.5f);
  text(c,new RectF(r.left,r.top+r.height()*.45f,r.right,r.bottom),playback.available?(playback.playing?"Ⅱ":"▶")+"  "+V11SystemSnapshot.mediaTime(playback.position):"—",color,.5f);break;
 case "c_0_60_time":case "c_0_100_time":case "c_0_150_time":case "c_1_4_time":{
  double value=speedSamples.result(id);
  String label=id.equals("c_1_4_time")?"1/4 mile":id.equals("c_0_60_time")?"0–60 km/h":id.equals("c_0_100_time")?"0–100 km/h":"0–150 km/h";
  RectF top=new RectF(r.left,r.top,r.right,r.top+r.height()*.4f),bottom=new RectF(r.left,top.bottom,r.right,r.bottom);
  text(c,top,label,color,.7f);text(c,bottom,Double.isFinite(value)?String.format(Locale.ROOT,"~%.1f s",value):"—",color,.72f);break;}
 case "s_diagram":{
  double value=freshFix()?speedSamples.acceleration():Double.NaN;
  RectF top=new RectF(r.left,r.top,r.right,r.top+r.height()*.55f),bottom=new RectF(r.left,top.bottom,r.right,r.bottom);
  text(c,top,Double.isFinite(value)?String.format(Locale.ROOT,"%+.2f m/s²",value):"—",color,.62f);
  text(c,bottom,"Accelerație GPS estimată",color,.46f);break;}
 case "c_average_speed":case "c_odometr":case "c_speed_max":case "c_time_all":case "c_time_stop":case "c_time_work":
  text(c,r,V11SystemSnapshot.tripValue(trip,id),color,.48f);break;
 case "a_bluetooth":case "a_wi_fi":case "a_battery":case "a_light":{
  String tag="";
  if(id.equals("a_bluetooth")&&sys.bluetooth!=V11SystemSnapshot.State.UNKNOWN)tag=sys.bluetooth==V11SystemSnapshot.State.ON?"bluetooth_on":"bluetooth_off";
  if(id.equals("a_wi_fi")&&sys.wifi!=V11SystemSnapshot.State.UNKNOWN)tag=sys.wifi==V11SystemSnapshot.State.ON?"wifi_on":"wifi_off";
  if(id.equals("a_battery")&&sys.batteryPercent>=0)tag="image"+Math.min(100,Math.max(0,Math.round(sys.batteryPercent/20f)*20));
  String name=tag.isEmpty()?"":ref(id,theme,v,tag);
  if(!name.isEmpty()&&bitmap("icons/"+name)!=null){
   image(c,new RectF(r.left,r.top,r.right,r.top+r.height()*.7f),"icons/"+name,0);
   text(c,new RectF(r.left,r.top+r.height()*.7f,r.right,r.bottom),sys.label(id),color,.7f);
  }else text(c,r,sys.label(id),color,.45f);break;}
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
 case "a_cput":text(c,r,Double.isFinite(cpuTemperature)?String.format(Locale.ROOT,"CPU %.1f °C",cpuTemperature):"CPU —",color,.4f);break;
 case "o_car":{Bitmap logo=cache.asset(ctx,originals.optString("CLP11/car_splash",""));if(logo!=null){p.setColor(Color.WHITE);p.setAlpha(255);c.drawBitmap(logo,null,NativeV11Images.fit(r,logo.getWidth(),logo.getHeight(),"contain"),p);}else text(c,r,"Alege sigla",color,.4f);break;}
 case "o_favorite":case "o_favorite_h":text(c,r,"Favorite · configurează",color,.35f);break;
 case "o_app":case "o_app_icon":text(c,r,"Alege aplicația",color,.36f);break;
 case "settings":case "o_menu":case "o_mic":if(hasSourceArtwork(id,theme,v))drawSourcePreview(c,r,id,theme,v);else text(c,r,id.equals("settings")?"Setări":id.equals("o_menu")?"Aplicații":"Voce",color,.4f);break;
 case "o_movement":text(c,r,moving()?"Deplasare":stationary()?"Staționare":"GPS —",color,.4f);break;
 case "n_navigation":drawSourcePreview(c,r,id,theme,v);break;
 case "n_sputnik":text(c,r,satellites>=0&&android.os.SystemClock.elapsedRealtime()-satelliteAt<=5000?usedSatellites+" / "+satellites+" GNSS":"GNSS —",color,.37f);break;
 case "n_address":text(c,r,weatherFresh()&&!weatherText("address").isEmpty()?weatherText("address"):weatherFresh()&&!weatherText("city").isEmpty()?weatherText("city"):"Adresă —",color,.34f);break;
 case "w_weather":case "sys_weather":{
  RectF top=new RectF(r.left,r.top,r.right,r.top+r.height()*.48f),bottom=new RectF(r.left,top.bottom,r.right,r.bottom);
  text(c,top,temperature(),color,.82f);String city=weatherText("city");text(c,bottom,(city.isEmpty()?"":city+" · ")+condition()+(weatherFresh()?"":" · neactualizat"),color,.48f);break;}
 case "n_altitude":text(c,r,fix!=null&&fix.hasAltitude()?Math.round(fix.getAltitude())+" m":"—",color,.4f);break;
 case "n_compass":if(v==0){image(c,r,"icons/"+ref(id,theme,v,"face_compass"),0);float h=heading();if(Float.isFinite(h))image(c,r,"icons/"+ref(id,theme,v,"strelka_compass"),h);text(c,new RectF(r.left,r.bottom-r.height()*.18f,r.right,r.bottom),headingText(),color,.6f);}else text(c,r,headingText(),color,.4f);break;
 case "n_inclinometr":{boolean ok=orientationFresh()&&Float.isFinite(pitch)&&Float.isFinite(roll);RectF top=new RectF(r.left,r.top,r.right,r.top+r.height()*.5f),bottom=new RectF(r.left,top.bottom,r.right,r.bottom);text(c,top,ok?String.format(Locale.ROOT,"Pitch %.1f°",correctedTilt(pitch,"pitch")):"Pitch —",color,.62f);text(c,bottom,ok?String.format(Locale.ROOT,"Roll %.1f° · %s",correctedTilt(roll,"roll"),tiltCalibrated()?"relativ":"dispozitiv"):"Roll —",color,.48f);break;}

 }
 if((id.equals("s_analog_speed")||id.equals("speedometer"))&&Float.isNaN(kmh))text(c,new RectF(r.left,r.bottom-r.height()*.22f,r.right,r.bottom),"GPS —",color,.55f);
 c.restore();
 }
}
