package com.davide.inkcompanion;
import java.util.*;
import org.json.*;
public class AnnotationTest {
 static int checks=0;
 static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 static Ink.Stroke artwork(float x,float y){Ink.Stroke s=new Ink.Stroke(true).add(x,y,1).add(x+300,y,1).add(x+300,y+250,1).add(x,y+250,1).add(x,y,1);s.pencil=true;return s;}
 public static void main(String[] args)throws Exception{
  ArrayList<Ink.Stroke> page=new ArrayList<>();page.add(artwork(200,200));
  Ink.Stroke detail=new Ink.Stroke(false).add(260,270,1).add(320,330,1).add(380,280,1);page.add(detail);check(DrawingAnnotations.onArtwork(detail,page),"Drawing inside the AI sketch is an annotation");
  Ink.Stroke written=new Ink.Stroke(false).add(100,550,1).add(150,570,1);check(!DrawingAnnotations.onArtwork(written,page),"New writing below the illustration remains a request");
  Ink.Stroke largeText=new Ink.Stroke(true).add(20,20,1).add(800,100,1);ArrayList<Ink.Stroke> textPage=new ArrayList<>();textPage.add(largeText);check(!DrawingAnnotations.onArtwork(new Ink.Stroke(false).add(200,60,1).add(250,70,1),textPage),"AI handwriting is not treated as a sketch");
  page.add(new Ink.Stroke(true).add(50,600,1).add(500,620,1));page.add(artwork(200,750));check(!DrawingAnnotations.onArtwork(new Ink.Stroke(false).add(260,620,1).add(320,640,1),page),"Separate drawings do not swallow the text gap between them");
  check(!DrawingAnnotations.onArtwork(artwork(250,250),page),"Only user strokes become annotations");
  detail.annotation=true;check(Ink.Stroke.read(detail.json()).annotation,"Annotations persist across restarts");check(Ink.resample(detail,2).annotation,"Annotation metadata survives resampling");ArrayList<Ink.Stroke> erase=new ArrayList<>();erase.add(detail);Ink.erase(erase,320,250,320,350,6);for(Ink.Stroke part:erase)check(part.annotation,"Eraser fragments stay annotations");
  JSONObject annotation=new JSONObject().put("intent","annotation").put("image_prompt","unexpected prompt").put("text","I will redraw it");check(!ImageDrawing.required(annotation),"Free annotations never call image generation");JSONObject valid=ResponseValidator.validate(annotation);check(valid.optString("text").isEmpty()&&!valid.has("image_prompt")&&valid.getJSONArray("visuals").length()==0,"Annotation response is a valid silent no-op");
  check(ImageDrawing.required(new JSONObject().put("intent","draw").put("recognized_user_text","disegna una mucca")),"Explicit new drawing request still reaches AI");
  System.out.println("Annotation tests passed: "+checks+" checks for overlay detection, preserved requests, persistence, erasing and API suppression");
 }
}
