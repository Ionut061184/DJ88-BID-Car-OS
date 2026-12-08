package ro.dj88bid.car;
public final class V11ShapeGeometryTest {
 static int n;
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;}
 static boolean near(float a,float b){return Math.abs(a-b)<0.001f;}
 public static void main(String[] args){
  float[] r=V11ShapeGeometry.radii("rect",200,100,null);check(r[0]==0&&r[7]==0,"rect");
  r=V11ShapeGeometry.radii("round",200,100,null);check(near(r[0],100)&&near(r[1],50),"ellipse");
  r=V11ShapeGeometry.radii("soft",200,100,null);check(near(r[0],36)&&near(r[1],18),"soft");
  r=V11ShapeGeometry.radii("pill",200,100,null);check(near(r[0],50)&&near(r[1],50),"pill");
  r=V11ShapeGeometry.radii("left",200,100,null);check(r[0]==100&&r[2]==0&&r[6]==100,"left");
  r=V11ShapeGeometry.radii("right",200,100,null);check(r[0]==0&&r[2]==100&&r[4]==100,"right");
  r=V11ShapeGeometry.radii("top",200,100,null);check(r[0]==100&&r[2]==100&&r[4]==0,"top");
  r=V11ShapeGeometry.radii("bottom",200,100,null);check(r[0]==0&&r[4]==100&&r[6]==100,"bottom");
  r=V11ShapeGeometry.radii("custom",200,100,new double[]{100,100,100,100});check(r[0]==100&&r[1]==50,"CSS overlap");
  r=V11ShapeGeometry.radii("custom",200,100,new double[]{-5,0,Double.NaN,20});check(r[0]==0&&r[4]==40&&r[6]==40,"bounds");
  float[] g=V11ShapeGeometry.gradient(200,100,0);check(near(g[0],100)&&near(g[1],100)&&near(g[3],0),"CSS angle 0");
  g=V11ShapeGeometry.gradient(200,100,90);check(near(g[0],0)&&near(g[2],200)&&near(g[1],50),"CSS angle 90");
  g=V11ShapeGeometry.gradient(200,100,180);check(near(g[1],0)&&near(g[3],100),"CSS angle 180");
  g=V11ShapeGeometry.gradient(200,100,270);check(near(g[0],200)&&near(g[2],0),"CSS angle 270");
  System.out.println("TOTAL "+n+" PASS");
 }
}
