package com.davide.inkcompanion;
import java.util.*;
import org.json.*;
final class Visuals {
 static float n(JSONObject o,String key,float fallback)throws JSONException{double v=o.optDouble(key,fallback);if(!Double.isFinite(v)||v< -1800||v>2700)throw new JSONException("Invalid visual coordinate");return (float)v;}
 static float dimension(JSONObject o,String key,float fallback)throws JSONException{float v=n(o,key,fallback);if(v<0||v>1800)throw new JSONException("Invalid visual dimension");return v;}
 static void paths(PenScene s,JSONArray paths)throws JSONException{if(paths==null)return;if(paths.length()>120)throw new JSONException("Too many paths");int total=0;for(int i=0;i<paths.length();i++){JSONArray points=paths.getJSONArray(i);Ink.Stroke stroke=new Ink.Stroke(true);for(int j=0;j<points.length();j++){if(++total>4000)throw new JSONException("Too many drawing points");JSONArray p=points.getJSONArray(j);double x=p.getDouble(0),y=p.getDouble(1);if(!Double.isFinite(x)||!Double.isFinite(y)||x< -1800||x>2700||y< -1800||y>2700)throw new JSONException("Invalid path point");stroke.add((float)x,(float)y,1);}if(stroke.points.size()>=2)s.ink.add(stroke);}}
 static String text(JSONObject o,String key){return MemoryBook.limit(o.optString(key,""),90);}
 static PenScene read(JSONObject o)throws Exception{
  String kind=o.optString("kind","sketch");
  if(kind.equals("chart"))return chart(o);
  if(kind.equals("flow"))return flow(o);
  PenScene s=Sketches.make(o.optString("subject",""));if(s!=null){String caption=o.optBoolean("_caption_requested",false)?text(o,"caption"):"";if(!caption.isEmpty())s.label(caption,220,400,550,24);return s;}
  s=new PenScene();paths(s,o.optJSONArray("paths"));if(kind.equals("generated"))for(Ink.Stroke stroke:s.ink){stroke.pencil=true;stroke.width=2.6f;}JSONArray shapes=o.optJSONArray("shapes");if(shapes==null||shapes.length()==0){if(s.ink.isEmpty())throw new JSONException("A visual must include a supported sketch subject or actual shapes");return s;}if(shapes.length()>80)throw new JSONException("Too many shapes");
  for(int i=0;i<shapes.length();i++){JSONObject q=shapes.getJSONObject(i);String type=q.optString("type","").toLowerCase(Locale.ROOT);if(type.equals("rect")||type.equals("rectangle")||type.equals("roundedrect"))type="box";if(type.equals("bezier")||type.equals("cubic"))type="curve";if(type.equals("circle")){type="ellipse";if(!q.has("rx"))q.put("rx",q.optDouble("r",30));if(!q.has("ry"))q.put("ry",q.optDouble("r",30));}float x=n(q,"x",n(q,"cx",0)),y=n(q,"y",n(q,"cy",0));
   switch(type){case "ellipse":s.ellipse(x,y,dimension(q,"rx",30),dimension(q,"ry",30));break;
   case "box":float w=dimension(q,"w",dimension(q,"width",100)),h=dimension(q,"h",dimension(q,"height",80));s.box(x,y,w,h,Math.min(dimension(q,"r",12),Math.min(w,h)/2));break;
   case "arrow":s.arrow(x,y,n(q,"x2",x),n(q,"y2",y));break;
   case "curve":s.bezier(x,y,n(q,"cx1",x),n(q,"cy1",y),n(q,"cx2",x),n(q,"cy2",y),n(q,"x2",x),n(q,"y2",y));break;
   case "line":s.line(x,y,n(q,"x2",x),n(q,"y2",y));break;
   case "path":case "polyline":case "polygon":JSONArray points=q.getJSONArray("points");paths(s,new JSONArray().put(points));if(type.equals("polygon")&&points.length()>1){Ink.Stroke polygon=s.ink.get(s.ink.size()-1);float[] first=polygon.points.get(0);polygon.add(first[0],first[1],first[2]);}break;
   case "label":s.label(text(q,"text"),x,y,Math.max(30,Math.min(n(q,"w",180),900-x)),22);break;
   default:throw new JSONException("Unknown shape type");
   }
  }int total=0;for(Ink.Stroke stroke:s.ink){total+=stroke.points.size();if(total>16000)throw new JSONException("Drawing geometry too large");}return s;
 }
 static PenScene flow(JSONObject o)throws Exception{
  JSONArray nodes=o.getJSONArray("nodes");if(nodes.length()<1||nodes.length()>8)throw new JSONException("Flow needs 1 to 8 nodes");PenScene s=new PenScene();
  float[] xx=new float[nodes.length()],yy=xx.clone();for(int i=0;i<nodes.length();i++){xx[i]=i%2==0?30:505;yy[i]=(i/2)*180;s.box(xx[i],yy[i],365,100,16);String label=nodes.get(i) instanceof JSONObject?text(nodes.getJSONObject(i),"text"):MemoryBook.limit(nodes.getString(i),65);s.label(label,xx[i]+18,yy[i]+16,329,24);}
  JSONArray edges=o.optJSONArray("edges");if(edges!=null){if(edges.length()>16)throw new JSONException("Too many edges");for(int i=0;i<edges.length();i++){JSONArray e=edges.getJSONArray(i);int a=e.getInt(0),b=e.getInt(1);if(a<0||b<0||a>=xx.length||b>=xx.length||a==b)continue;if(a/2==b/2)s.arrow(xx[a]+(xx[b]>xx[a]?365:0),yy[a]+50,xx[b]+(xx[b]>xx[a]?0:365),yy[b]+50);else s.arrow(xx[a]+182,yy[a]+(yy[b]>yy[a]?100:0),xx[b]+182,yy[b]+(yy[b]>yy[a]?0:100));}}return s;
 }
 static PenScene chart(JSONObject o)throws Exception{
  String type=o.optString("type","line");if(!Arrays.asList("line","bar","scatter","pie").contains(type))throw new JSONException("Unknown chart type");
  JSONArray labels=o.optJSONArray("categories");String[] cats=new String[labels==null?0:labels.length()];if(cats.length>40)throw new JSONException("Too many categories");for(int i=0;i<cats.length;i++)cats[i]=MemoryBook.limit(labels.getString(i),16);
  ArrayList<NumericChart.Series> series=new ArrayList<>();JSONArray a=o.optJSONArray("series");String expression=o.optString("function","");
  if(!expression.isEmpty()){double min=o.optDouble("xmin",-5),max=o.optDouble("xmax",5);if(!Double.isFinite(min)||!Double.isFinite(max)||max<=min||max-min>1e9)throw new JSONException("Invalid function range");Formula f=new Formula(expression);double[] x=new double[241],y=new double[241];for(int i=0;i<x.length;i++){x[i]=min+(max-min)*i/(x.length-1);y[i]=f.value(x[i]);if(Math.abs(y[i])>1e6)y[i]=Double.NaN;}series.add(new NumericChart.Series(expression,x,y));cats=new String[0];}
  else {if(a==null||a.length()<1||a.length()>3)throw new JSONException("Chart requires numeric series");for(int k=0;k<a.length();k++){JSONObject q=a.getJSONObject(k);JSONArray v=q.getJSONArray("values"),xs=q.optJSONArray("x");if(v.length()<1||v.length()>100||xs!=null&&xs.length()!=v.length()||cats.length>0&&cats.length!=v.length())throw new JSONException("Mismatched chart data");double[] x=new double[v.length()],y=x.clone();for(int i=0;i<x.length;i++){x[i]=cats.length>0||xs==null?i:xs.getDouble(i);y[i]=v.getDouble(i);if(!Double.isFinite(x[i])||!Double.isFinite(y[i]))throw new JSONException("Non-finite data");}series.add(new NumericChart.Series(text(q,"name"),x,y));}}
  PenScene s=NumericChart.draw(type,series,cats,text(o,"title"),text(o,"xlabel"),text(o,"ylabel"));if(o.optBoolean("illustrative",false))s.label(o.optString("illustrative_label","Illustrative example"),112,535,720,22);return s;
 }
}
