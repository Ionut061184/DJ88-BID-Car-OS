package ro.dj88bid.car;
import android.graphics.*;
import org.json.*;

/** Native container surface. Original V11 shape fields are retained by name. */
final class NativeV11Shape {
    static JSONObject defaults(){JSONObject s=new JSONObject();try{
        s.put("preset","rect").put("fill","transparent").put("color","#521722").put("color2","#1c090d").put("alpha",100).put("angle",135).put("stroke","#c4a06f").put("strokeWidth",0).put("strokeAlpha",100).put("clip",true).put("shadow",false).put("fit","cover").put("corners",new JSONArray().put(20).put(20).put(20).put(20));
    }catch(JSONException e){throw new IllegalStateException(e);}return s;}
    static int color(String text,int fallback){try{return Color.parseColor(text);}catch(Exception e){return fallback;}}
    static int alpha(int c,double percent){return (c&0xffffff)|(Math.round((float)V11ShapeGeometry.bound(percent,100,0,100)*2.55f)<<24);}
    static Path outline(RectF r,JSONObject s){
        double[] corners=new double[4];JSONArray a=s.optJSONArray("corners");for(int k=0;k<4;k++)corners[k]=a==null?20:a.optDouble(k,20);
        Path path=new Path();path.addRoundRect(r,V11ShapeGeometry.radii(s.optString("preset","rect"),r.width(),r.height(),corners),Path.Direction.CW);return path;
    }
    static void surface(Canvas c,RectF r,JSONObject s,Path path,float density){
        Paint p=new Paint(3);String fill=s.optString("fill","transparent");
        if(s.optBoolean("shadow",false)){
            if(fill.equals("material")){
                double[] dir=V11Lighting.direction(s.optDouble("lightAngle",135));float extent=(float)V11Lighting.bevel(s.optDouble("depth",35)/100,r.width(),r.height());
                float offset=Math.min(12*density,extent+2*density);
                c.save();c.translate((float)dir[0]*offset,(float)dir[1]*offset);
                p.setStyle(Paint.Style.STROKE);for(int k=4;k>=1;k--){p.setStrokeWidth(k*density*1.5f);p.setColor(0x10000000);c.drawPath(path,p);}
                p.setStyle(Paint.Style.FILL);p.setColor(0x38000000);c.drawPath(path,p);c.restore();
            }else{p.setColor(0x55000000);c.save();c.translate(2*density,4*density);c.drawPath(path,p);c.restore();}
        }
        if(fill.equals("material")&&NativeV11Materials.draw(c,r,path,s))return;
        if(fill.equals("solid")||fill.equals("gradient")){
            int first=alpha(color(s.optString("color"),0xff521722),s.optDouble("alpha",100));
            p.setColor(first);
            if(fill.equals("gradient")&&r.width()>0&&r.height()>0){float[] xy=V11ShapeGeometry.gradient(r.width(),r.height(),s.optDouble("angle",135));p.setShader(new LinearGradient(r.left+xy[0],r.top+xy[1],r.left+xy[2],r.top+xy[3],first,alpha(color(s.optString("color2"),0xff1c090d),s.optDouble("alpha",100)),Shader.TileMode.CLAMP));}
            c.drawPath(path,p);
        }
    }
    static void stroke(Canvas c,JSONObject s,Path path,float density){
        float width=(float)V11ShapeGeometry.bound(s.optDouble("strokeWidth"),0,0,20)*density;if(width<=0)return;
        Paint p=new Paint(3);p.setColor(alpha(color(s.optString("stroke"),0xffc4a06f),s.optDouble("strokeAlpha",100)));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width*2);
        c.save();c.clipPath(path);c.drawPath(path,p);c.restore();
    }
}
