package com.davide.inkcompanion;

import org.json.*;
import java.util.*;

/** Platform-independent geometry shared by input, persistence and animation. */
public final class Ink {
    public static final float WIDTH=1000, HEIGHT=7000;
    public static int unusedPage(java.io.File directory,int current,int last) {
        int next=Math.max(current,last)+1;
        while(new java.io.File(directory,"page-"+next+".json").exists())next++;
        return next;
    }
    public static final class Stroke {
        public final ArrayList<float[]> points=new ArrayList<>();
        public boolean ai;
        public boolean pencil;
        public boolean annotation;
        public float width=2.4f;
        public Stroke(boolean ai) { this.ai=ai; }
        public Stroke add(float x,float y,float pressure) {
            if(Float.isFinite(x)&&Float.isFinite(y)) points.add(new float[]{x,y,pressure});
            return this;
        }
        public float bottom() { float b=0; for(float[] p:points)b=Math.max(b,p[1]); return b; }
        public JSONObject json() throws JSONException {
            JSONArray a=new JSONArray(); for(float[] p:points)a.put(new JSONArray(p));
            return new JSONObject().put("ai",ai).put("pencil",pencil).put("annotation",annotation).put("w",width).put("p",a);
        }
        public static Stroke read(JSONObject o) throws JSONException {
            Stroke s=new Stroke(o.optBoolean("ai")); s.width=(float)o.optDouble("w",2.4);s.pencil=o.optBoolean("pencil",false);s.annotation=o.optBoolean("annotation",false);
            JSONArray a=o.getJSONArray("p");
            for(int i=0;i<a.length();i++){JSONArray p=a.getJSONArray(i);s.add((float)p.getDouble(0),(float)p.getDouble(1),(float)p.optDouble(2,1));}
            return s;
        }
    }
    public static List<Stroke> normalize(List<Stroke> input) {
        float x0=Float.MAX_VALUE,y0=Float.MAX_VALUE,x1=-Float.MAX_VALUE,y1=-Float.MAX_VALUE;
        for(Stroke s:input)for(float[] p:s.points){x0=Math.min(x0,p[0]);y0=Math.min(y0,p[1]);x1=Math.max(x1,p[0]);y1=Math.max(y1,p[1]);}
        ArrayList<Stroke> result=new ArrayList<>(); if(x0==Float.MAX_VALUE)return result;
        float scale=1/Math.max(8,Math.max(x1-x0,y1-y0));
        for(Stroke s:input){Stroke t=new Stroke(true);for(float[] p:s.points)t.add((p[0]-x0)*scale,(p[1]-y0)*scale,p[2]);result.add(t);}return result;
    }
    public static Stroke transform(Stroke s,float x,float y,float size) {
        Stroke t=new Stroke(true);t.width=2.1f;t.pencil=s.pencil;t.annotation=s.annotation;for(float[] p:s.points)t.add(x+p[0]*size,y+p[1]*size,p[2]);return t;
    }
    public static float[] bounds(List<Stroke> strokes) {
        float left=Float.POSITIVE_INFINITY,top=Float.POSITIVE_INFINITY,right=Float.NEGATIVE_INFINITY,bottom=Float.NEGATIVE_INFINITY;
        for(Stroke s:strokes)for(float[] p:s.points){left=Math.min(left,p[0]);top=Math.min(top,p[1]);right=Math.max(right,p[0]);bottom=Math.max(bottom,p[1]);}
        return left==Float.POSITIVE_INFINITY?new float[]{0,0,0,0}:new float[]{left,top,right,bottom};
    }
    public static float glyphAdvance(List<Stroke> glyph,float drawingScale,float em) {
        float[] box=bounds(glyph);return Math.max(em*.24f,(box[2]-box[0])*drawingScale)+em*.2f;
    }
    public static boolean needsShapedText(String text){
        int latin=0,other=0;
        for(int cp:text.codePoints().toArray())if(Character.isLetter(cp)){
            Character.UnicodeScript script=Character.UnicodeScript.of(cp);
            if(script==Character.UnicodeScript.LATIN)latin++;else if(script!=Character.UnicodeScript.COMMON&&script!=Character.UnicodeScript.INHERITED)other++;
        }
        return other>latin;
    }
    static float distanceSquared(float x,float y,float ax,float ay,float bx,float by){
        float dx=bx-ax,dy=by-ay,d=dx*dx+dy*dy;
        float t=d==0?0:Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/d));
        float px=x-ax-t*dx,py=y-ay-t*dy;return px*px+py*py;
    }
    /** Cut only ink touched by the swept eraser; retain the remaining pen paths. */
    public static boolean erase(List<Stroke> ink,float ax,float ay,float bx,float by,float radius){
        ArrayList<Stroke> edited=new ArrayList<>();boolean any=false;
        float x0=Math.min(ax,bx)-radius,y0=Math.min(ay,by)-radius,x1=Math.max(ax,bx)+radius,y1=Math.max(ay,by)+radius;
        for(Stroke original:ink){
            float[] box=bounds(Collections.singletonList(original));
            if(box[2]<x0||box[0]>x1||box[3]<y0||box[1]>y1){edited.add(original);continue;}
            ArrayList<Stroke> pieces=new ArrayList<>();Stroke piece=null;boolean touched=false;
            float[] previous=null;
            for(int i=0;i<original.points.size();i++){
                float[] a=i==0?original.points.get(0):original.points.get(i-1),b=original.points.get(i);
                int count=Math.max(1,(int)Math.ceil(Math.hypot(b[0]-a[0],b[1]-a[1])/Math.max(1,radius/3)));
                for(int step=i==0?0:1;step<=count;step++){
                    float t=step/(float)count;float[] p={a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t};
                    boolean inside=distanceSquared(p[0],p[1],ax,ay,bx,by)<=radius*radius;
                    if(inside){touched=true;if(piece!=null){if(previous!=null)piece.add(previous[0],previous[1],previous[2]);pieces.add(piece);piece=null;}}
                    else {if(piece==null){piece=new Stroke(original.ai);piece.width=original.width;piece.pencil=original.pencil;piece.annotation=original.annotation;}piece.add(p[0],p[1],p[2]);}
                    previous=p;
                }
            }
            if(piece!=null)pieces.add(piece);
            if(touched){any=true;edited.addAll(pieces);}else edited.add(original);
        }
        if(any){ink.clear();ink.addAll(edited);}return any;
    }
    /** Uniform path spacing keeps animation speed independent of digitizer sample rate. */
    public static Stroke resample(Stroke source,float spacing) {
        Stroke target=new Stroke(source.ai);target.width=source.width;target.pencil=source.pencil;target.annotation=source.annotation;
        if(source.points.isEmpty())return target;
        float[] first=source.points.get(0);target.add(first[0],first[1],first[2]);
        float remaining=spacing;
        for(int i=1;i<source.points.size();i++){
            float[] a=source.points.get(i-1),b=source.points.get(i);
            float x=a[0],y=a[1],pressure=a[2],distance=(float)Math.hypot(b[0]-x,b[1]-y);
            while(distance>=remaining&&distance>0){float ratio=remaining/distance;x+=(b[0]-x)*ratio;y+=(b[1]-y)*ratio;pressure+=(b[2]-pressure)*ratio;target.add(x,y,pressure);distance=(float)Math.hypot(b[0]-x,b[1]-y);remaining=spacing;}
            remaining-=distance;
        }
        float[] last=source.points.get(source.points.size()-1);target.add(last[0],last[1],last[2]);return target;
    }
    /** Simple original single-line alphabet: real pen paths, not outlines of a font. */
    public static Map<String,List<Stroke>> alphabet() {
        String[] forms={
            "a:8,3 6,2 2,3 1,6 2,8 5,8 8,5 8,2 8,8 10,8",
            "b:1,0 1,8 1,5 4,2 7,3 8,5 7,7 4,8 1,7",
            "c:8,3 6,2 3,2 1,4 1,6 3,8 6,8 8,7",
            "d:8,0 8,8 8,3 5,2 2,3 1,6 3,8 6,7 8,5",
            "e:1,5 7,5 8,4 7,2 4,2 1,4 1,6 3,8 6,8 8,7",
            "f:2,11 3,2 5,0 7,0|0,4 7,4",
            "g:8,3 5,2 2,3 1,6 3,8 6,7 8,4 8,10 6,12 3,12 1,11",
            "h:1,0 1,8 2,5 5,2 7,3 8,8",
            "i:3,3 3,8 5,8|3,0 3,0.3",
            "j:5,3 5,10 3,12 1,11|5,0 5,0.3",
            "k:1,0 1,8|7,2 1,6 4,5 8,8",
            "l:2,0 2,7 3,8 5,8",
            "m:1,8 1,2 1,5 4,2 6,3 6,8 6,5 9,2 11,3 11,8",
            "n:1,8 1,2 1,5 4,2 7,3 8,8",
            "o:5,2 2,3 1,5 2,7 5,8 8,6 8,4 5,2",
            "p:1,12 1,2 1,4 4,2 7,3 8,5 7,7 4,8 1,6",
            "q:8,12 8,2 8,4 5,2 2,3 1,6 3,8 6,7 8,5",
            "r:1,8 1,2 1,5 4,2 7,3",
            "s:8,3 5,2 2,3 2,4 7,6 8,7 6,8 3,8 1,7",
            "t:4,0 4,7 5,8 8,7|1,3 8,3",
            "u:1,2 1,6 2,8 5,8 8,5 8,2 8,8",
            "v:1,2 4,8 8,2",
            "w:1,2 3,8 6,3 8,8 11,2",
            "x:1,2 8,8|8,2 1,8",
            "y:1,2 3,7 6,7 8,2 7,9 5,12 2,12",
            "z:1,2 8,2 1,8 8,8",
            "0:5,0 2,1 1,4 2,7 5,8 8,7 9,4 8,1 5,0",
            "1:2,2 5,0 5,8|2,8 8,8",
            "2:1,2 3,0 6,0 8,2 7,4 1,8 8,8",
            "3:1,1 4,0 7,1 7,3 4,4 7,5 8,7 5,8 1,7",
            "4:7,8 7,0 1,5 9,5",
            "5:8,0 2,0 1,4 5,3 8,5 7,7 4,8 1,7",
            "6:8,1 5,0 2,2 1,6 3,8 6,8 8,6 7,4 4,3 1,5",
            "7:1,0 8,0 3,8",
            "8:4,4 1,2 3,0 6,0 8,2 4,4 1,6 3,8 6,8 8,6 4,4",
            "9:8,4 5,5 2,4 1,2 3,0 6,0 8,2 8,6 6,8 2,8",
            ".:3,8 3.2,8",",:3,8 2,10","!:3,0 3,5|3,8 3.2,8",
            "?:1,2 3,0 6,0 8,2 7,4 4,5 4,6|4,8 4.2,8",
            "::3,3 3.2,3|3,8 3.2,8",";:3,3 3.2,3|3,8 2,10",
            "-:1,4 7,4","+:4,1 4,7|1,4 7,4","=:1,3 8,3|1,6 8,6",
            "(:6,0 3,2 2,4 3,7 6,9",") :2,0 5,2 6,4 5,7 2,9",
            "/:1,9 8,0","':3,0 3,2","\":2,0 2,2|5,0 5,2",
            "%:1,8 8,0|2,0 1,1 2,2 3,1 2,0|7,6 6,7 7,8 8,7 7,6"
        };
        HashMap<String,List<Stroke>> map=new HashMap<>();
        for(String form:forms){int c=form.indexOf(':',1);String key=form.substring(0,c).trim();String data=form.substring(c+1);ArrayList<Stroke> list=new ArrayList<>();for(String line:data.split("\\|")){Stroke s=new Stroke(true);for(String pair:line.split(" ")){String[] v=pair.split(",");s.add(Float.parseFloat(v[0])/12,Float.parseFloat(v[1])/12,1);}list.add(s);}map.put(key,list);}
        return map;
    }
}
