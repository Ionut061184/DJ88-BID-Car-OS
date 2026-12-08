package ro.dj88bid.car;
import android.app.Activity;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import java.util.*;

/** Separate public widget host. No private APIs. */
final class NativeV11WidgetHost {
    static final int BIND=7120,CONFIGURE=7121;
    interface Sink {void bound(int id,String label);}
    private final Activity activity;
    private final AppWidgetManager manager;
    private final AppWidgetHost host;
    private final SharedPreferences prefs;
    private int pending=-1;
    private Sink sink;
    NativeV11WidgetHost(Activity a){
        activity=a;manager=AppWidgetManager.getInstance(a);host=new AppWidgetHost(a,8802);
        prefs=a.getSharedPreferences("v11_widget_host",Context.MODE_PRIVATE);
        int abandoned=prefs.getInt("pending",-1);
        if(abandoned>=0){try{host.deleteAppWidgetId(abandoned);}catch(RuntimeException ignored){}prefs.edit().remove("pending").apply();}
    }
    List<AppWidgetProviderInfo> providers(){
        try{List<AppWidgetProviderInfo> list=new ArrayList<>(manager.getInstalledProviders());list.sort(Comparator.comparing(x->x.loadLabel(activity.getPackageManager()),String.CASE_INSENSITIVE_ORDER));return list;}
        catch(RuntimeException e){return Collections.emptyList();}
    }
    void bind(AppWidgetProviderInfo info,Sink done){
        if(pending>=0)return;
        try{
            pending=host.allocateAppWidgetId();prefs.edit().putInt("pending",pending).commit();sink=done;
            if(manager.bindAppWidgetIdIfAllowed(pending,info.provider))configure();
            else activity.startActivityForResult(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,info.provider),BIND);
        }catch(RuntimeException e){cancel();notice("Autorizarea widgetului nu a pornit.");}
    }
    boolean result(int request,int result,Intent data){
        if(request!=BIND&&request!=CONFIGURE)return false;
        if(pending<0)return true;
        if(result!=Activity.RESULT_OK||(data!=null&&data.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)&&data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1)!=pending)){cancel();return true;}
        if(request==BIND)configure();else finishBinding();
        return true;
    }
    private void configure(){
        try{AppWidgetProviderInfo info=manager.getAppWidgetInfo(pending);
            if(info==null){cancel();return;}
            if(info.configure!=null)host.startAppWidgetConfigureActivityForResult(activity,pending,0,CONFIGURE,null);
            else finishBinding();
        }catch(RuntimeException e){cancel();notice("Configurarea widgetului a eșuat.");}
    }
    private void finishBinding(){
        try{
            AppWidgetProviderInfo info=manager.getAppWidgetInfo(pending);if(info==null){cancel();return;}
            int id=pending;Sink callback=sink;pending=-1;sink=null;prefs.edit().remove("pending").apply();
            Set<String> ids=new HashSet<>(prefs.getStringSet("authorized",Collections.emptySet()));ids.add(Integer.toString(id));
            prefs.edit().putStringSet("authorized",ids).apply();
            if(callback!=null)callback.bound(id,info.loadLabel(activity.getPackageManager()));
        }catch(RuntimeException e){cancel();notice("Widgetul nu a putut fi configurat.");}
    }
    AppWidgetHostView view(int id){
        if(!prefs.getStringSet("authorized",Collections.emptySet()).contains(Integer.toString(id)))return null;
        try{AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);return info==null?null:host.createView(activity,id,info);}
        catch(RuntimeException e){return null;}
    }
    void size(int id,int w,int h){
        float density=activity.getResources().getDisplayMetrics().density;
        int dw=Math.max(1,Math.round(w/density)),dh=Math.max(1,Math.round(h/density));
        Bundle b=new Bundle();b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,dw);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,dw);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,dh);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,dh);
        try{manager.updateAppWidgetOptions(id,b);}catch(RuntimeException ignored){}
    }
    void start(){try{host.startListening();}catch(RuntimeException ignored){}}
    void stop(){try{host.stopListening();}catch(RuntimeException ignored){}}
    void close(){stop();cancel();}
    private void cancel(){if(pending>=0)try{host.deleteAppWidgetId(pending);}catch(RuntimeException ignored){}pending=-1;sink=null;prefs.edit().remove("pending").apply();}
    private void notice(String text){android.widget.Toast.makeText(activity,text,android.widget.Toast.LENGTH_SHORT).show();}
}
