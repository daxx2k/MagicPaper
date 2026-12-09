package com.davide.inkcompanion;
public class NotebookLetteringTest {
 public static void main(String[] args){
  for(int style=0;style<4;style++)for(String text:new String[]{"Ciao! Come stai?","I'm doing well.","\u00c8 bello, perch\u00e9 s\u00ec!","I\u2019m here."}){
   java.util.List<Ink.Stroke> paths=NotebookLettering.layout(text,1000,1300,100,style,36);
   if(paths==null||paths.isEmpty())throw new AssertionError("Missing lettering: "+text);
   for(Ink.Stroke path:paths)for(float[] point:path.points)if(!Float.isFinite(point[0])||!Float.isFinite(point[1])||point[0]<0||point[0]>1000||point[1]<0||point[1]>1300)throw new AssertionError("Bounds");
  }
  if(NotebookLettering.layout("Hello",1000,1300,1295,0,36)!=null)throw new AssertionError("Overflow");
  if(NotebookLettering.layout("\u4f60\u597d",1000,1300,100,0,36)!=null)throw new AssertionError("Unsupported alphabet fallback");
  System.out.println("Lettering checks passed for all styles, accents, punctuation, bounds and fallback.");
 }
}
