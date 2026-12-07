package ro.dj88bid.quantumeditor;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import android.content.Intent;
import android.net.Uri;
import android.app.AlertDialog;
import android.widget.Toast;
import java.io.*;
import java.util.Base64;

public class EditorActivity extends Activity {
 private WebView web;
 private ValueCallback<Uri[]> chooser;
 private String pendingDownload;
 private void fullscreen(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onCreate(Bundle b){
 super.onCreate(b); fullscreen(); web=new WebView(this);
 WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true); s.setAllowContentAccess(true); s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
 s.setMediaPlaybackRequiresUserGesture(true);
 web.setWebViewClient(new WebViewClient(){
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !r.getUrl().toString().startsWith("file:///android_asset/editor.html");}
 });
 web.setWebChromeClient(new WebChromeClient(){
 @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> c,FileChooserParams p){
 if(chooser!=null)chooser.onReceiveValue(null); chooser=c;
 try{startActivityForResult(p.createIntent(),10);}catch(Exception e){chooser.onReceiveValue(null);chooser=null;}return true;
 }});
 web.setDownloadListener((url,ua,cd,mime,len)->{
 if(url.startsWith("blob:")){web.evaluateJavascript("(async()=>{const b=await (await fetch("+org.json.JSONObject.quote(url)+")).blob();const r=new FileReader();r.onload=()=>EditorExport.save(r.result);r.readAsDataURL(b)})()",null);}
 else if(url.startsWith("data:"))saveData(url);
 else Toast.makeText(this,"Export extern indisponibil",Toast.LENGTH_SHORT).show();
 });
 web.addJavascriptInterface(new Object(){@JavascriptInterface public void save(String data){runOnUiThread(()->saveData(data));}},"EditorExport");
 web.addJavascriptInterface(new SmartAndroid(this),"SmartAndroid");
 setContentView(web);web.loadUrl("file:///android_asset/editor.html");
 }
 private void saveData(String data){if(data==null||!data.startsWith("data:")||!data.contains(";base64,"))return;pendingDownload=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"DJ88-theme.json");startActivityForResult(i,11);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==10&&chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));chooser=null;}else if(r==11){if(c==RESULT_OK&&d!=null&&pendingDownload!=null){try(OutputStream o=getContentResolver().openOutputStream(d.getData())){o.write(android.util.Base64.decode(pendingDownload.substring(pendingDownload.indexOf(',')+1),android.util.Base64.DEFAULT));Toast.makeText(this,"Salvat",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Export eșuat",Toast.LENGTH_LONG).show();}}pendingDownload=null;}fullscreen();}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)fullscreen();}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setMessage("Închizi editorul? Salvează modificările înainte de ieșire.").setNegativeButton("Renunță",null).setPositiveButton("Ieșire",(d,w)->finish()).show();}
}
