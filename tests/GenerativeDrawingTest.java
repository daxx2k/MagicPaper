package com.davide.inkcompanion;
import org.json.*;
import java.util.*;
public class GenerativeDrawingTest {
 static int checked=0;
 static void check(boolean b,String why){checked++;if(!b)throw new AssertionError(why);}
 static void dot(int[] p,int w,int x,int y){if(x>=0&&y>=0&&x<w&&y<p.length/w)p[y*w+x]=0xff111111;}
 static void line(int[] p,int w,int x0,int y0,int x1,int y1){int n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0));for(int i=0;i<=n;i++){int x=x0+(x1-x0)*i/Math.max(1,n),y=y0+(y1-y0)*i/Math.max(1,n);for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)dot(p,w,x+dx,y+dy);}}
 public static void main(String[] args)throws Exception{
  JSONObject request=new JSONObject().put("intent","draw").put("recognized_user_text","draw a cow riding a bicycle on the moon").put("image_prompt","A cow riding a bicycle on the moon");
  check(ImageDrawing.required(request),"Arbitrary imaginative scene routes to image generation");JSONObject body=ImageDrawing.payload(request,ImageDrawing.DEFAULT_MODEL);check(body.getString("prompt").contains("cow riding a bicycle on the moon"),"All scene details sent to image model");check(body.getString("output_format").equals("png")&&body.getInt("n")==1,"One PNG per drawing request");
  check(!ImageDrawing.required(new JSONObject("{\"intent\":\"chart\",\"recognized_user_text\":\"plot these numbers\"}")),"Data plots keep exact numeric renderer");
  check(!ImageDrawing.required(new JSONObject("{\"intent\":\"game\",\"recognized_user_text\":\"draw an O\",\"game\":{\"board\":\"X........\"}}")),"Tris never calls the image model");
  check(!ImageDrawing.required(new JSONObject("{\"intent\":\"answer\",\"recognized_user_text\":\"ciao\"}")),"Greetings do not generate images");
  check(!ImageDrawing.required(new JSONObject("{\"intent\":\"draw\",\"needs_clarification\":true}")),"Unreadable requests do not generate speculative images");
  for(String phrase:new String[]{"puoi disegnarmi uno zombie?","mi disegni uno zombie?","fammi un disegno di uno zombie","could you draw me a zombie?"}){
   JSONObject zombie=new JSONObject().put("intent","answer").put("recognized_user_text",phrase).put("text","Uno zombie è un personaggio immaginario.");check(ImageDrawing.required(zombie),"Explicit drawing request overrides a descriptive answer: "+phrase);check(ImageDrawing.payload(zombie,ImageDrawing.DEFAULT_MODEL).getString("prompt").contains("zombie"),"Zombie request goes to image generation without any subject preset");
  }
  check(ImageDrawing.required(new JSONObject().put("intent","chart").put("recognized_user_text","puoi disegnarmi uno zombie?")),"Incorrect chart classification cannot swallow an illustration request");
  check(ImageDrawing.required(new JSONObject().put("intent","annotation").put("recognized_user_text","disegna uno zombie")),"Clear written request is not mistaken for a free annotation");
  check(!ImageDrawing.required(new JSONObject().put("intent","answer").put("recognized_user_text","che cos'è uno zombie?")),"A genuine question about zombies remains a written answer");
  check(!ImageDrawing.required(new JSONObject().put("intent","draw").put("recognized_user_text","non disegnarmi uno zombie").put("image_prompt","zombie")),"Negative request cannot trigger image generation");
  int w=160,h=160;int[] p=new int[w*h];Arrays.fill(p,0xffffffff);line(p,w,30,30,130,30);line(p,w,130,30,130,130);line(p,w,130,130,30,130);line(p,w,30,130,30,30);line(p,w,30,80,130,80);PenScene scene=RasterInk.trace(p,w,h);check(scene.ink.size()>=3,"Closed contour and branching strokes survive thinning");
  int points=0;JSONArray paths=new JSONArray();for(Ink.Stroke s:scene.ink){JSONArray path=new JSONArray();points+=s.points.size();for(float[] v:s.points){check(Float.isFinite(v[0]+v[1]),"Finite traced points");path.put(new JSONArray(new float[]{v[0],v[1]}));}paths.put(path);}check(points<4000&&paths.length()<=120,"Generated pen paths fit scene limits");
  request.put("visuals",new JSONArray().put(new JSONObject().put("kind","generated").put("paths",paths)));JSONObject valid=ResponseValidator.validate(request);check(!Visuals.read(valid.getJSONArray("visuals").getJSONObject(0)).ink.isEmpty(),"Generated image paths pass actual rendering pipeline");check(valid.getString("text").isEmpty(),"Generated drawing has no spoken acknowledgement");
  Arrays.fill(p,0xffffffff);boolean failed=false;try{RasterInk.trace(p,w,h);}catch(IllegalArgumentException e){failed=true;}check(failed,"Blank image is not reported as a completed drawing");
  Arrays.fill(p,0);failed=false;try{RasterInk.trace(p,w,h);}catch(IllegalArgumentException e){failed=true;}check(failed,"Transparency is composited to white");
  System.out.println("Generative drawing tests passed: "+checked+" checks for arbitrary-subject routing, payloads, tracing, bounds and final rendering");
 }
}
