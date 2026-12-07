package ro.dj88bid.quantumeditor;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.util.*;

public final class SmartAndroid {
 private final Context context;
 SmartAndroid(Context context){this.context=context;}
 @JavascriptInterface public String listApps(){
 JSONArray result=new JSONArray();
 PackageManager pm=context.getPackageManager();
 List<ResolveInfo> apps=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
 apps.sort(Comparator.comparing(a->a.loadLabel(pm).toString(),String.CASE_INSENSITIVE_ORDER));
 Set<String> seen=new HashSet<>();
 for(ResolveInfo a:apps){
 try{
 String pkg=a.activityInfo.packageName, component=a.activityInfo.name;
 if(pkg.equals(context.getPackageName())||!a.activityInfo.exported||!seen.add(pkg+"/"+component))continue;
 JSONObject item=new JSONObject();
 item.put("label",a.loadLabel(pm).toString());item.put("name",a.loadLabel(pm).toString());
 item.put("packageName",pkg);item.put("package",pkg);item.put("activity",component);
 item.put("embeddedSupported",false);
 Drawable icon=a.loadIcon(pm);
 Bitmap image=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);
 icon.setBounds(0,0,64,64);icon.draw(new Canvas(image));
 ByteArrayOutputStream bytes=new ByteArrayOutputStream();
 image.compress(Bitmap.CompressFormat.PNG,100,bytes);image.recycle();
 item.put("icon","data:image/png;base64,"+Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP));
 result.put(item);
 }catch(Exception ignored){}
 }
 return result.toString();
 }
 @JavascriptInterface public String embeddingStatus(){
 return "UNSUPPORTED_UNTIL_DEVICE_VALIDATION";
 }
}
