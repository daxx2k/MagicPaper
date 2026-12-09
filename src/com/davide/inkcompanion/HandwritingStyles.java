package com.davide.inkcompanion;
import java.util.*;
/** Original monoline pen alphabets. No platform font switching or outlined glyphs. */
final class HandwritingStyles {
 static final String[] NAMES={"Original / My handwriting","Childlike","Rounded","Neat print"};
 static float weight(int style){return style==1?3.1f:style==3?1.9f:2.1f;}
 static Map<String,List<Ink.Stroke>> make(int style){
  Map<String,List<Ink.Stroke>> base=Ink.alphabet();if(style==0)return base;
  HashMap<String,List<Ink.Stroke>> out=new HashMap<>();
  for(String key:base.keySet()){ArrayList<Ink.Stroke> glyph=new ArrayList<>();for(Ink.Stroke s:base.get(key)){Ink.Stroke t=smooth(s,style==3?.14f:.24f,style==1?1:2);if(style==3)for(float[] p:t.points)p[0]*=.86f;glyph.add(t);}out.put(key,glyph);}
  if(style==1){for(char c='a';c<='z';c++){PenScene g=child(c);ArrayList<Ink.Stroke> paths=new ArrayList<>();for(Ink.Stroke s:g.ink)paths.add(Ink.transform(s,0,0,1/12f));out.put(String.valueOf(c),paths);}}
  String[] caps={"A:0,8 4,0 8,8|2,5 6,5","B:1,8 1,0 5,0 8,2 6,4 1,4|6,4 8,6 6,8 1,8","C:8,1 6,0 3,0 1,2 1,6 3,8 6,8 8,7","D:1,0 1,8 5,8 8,6 8,2 5,0 1,0","E:8,0 1,0 1,8 8,8|1,4 6,4","F:8,0 1,0 1,8|1,4 6,4","G:8,1 6,0 3,0 1,2 1,6 3,8 7,8 8,6 8,4 5,4","H:1,0 1,8|8,0 8,8|1,4 8,4","I:1,0 7,0|4,0 4,8|1,8 7,8","J:8,0 8,6 6,8 3,8 1,6","K:1,0 1,8|8,0 1,4 8,8","L:1,0 1,8 8,8","M:1,8 1,0 5,5 9,0 9,8","N:1,8 1,0 8,8 8,0","O:4,0 1,1 0,4 1,7 4,8 7,7 8,4 7,1 4,0","P:1,8 1,0 6,0 8,2 6,4 1,4","Q:4,0 1,1 0,4 1,7 4,8 7,7 8,4 7,1 4,0|5,5 9,9","R:1,8 1,0 6,0 8,2 6,4 1,4|5,4 9,8","S:8,1 6,0 2,0 1,2 3,4 6,4 8,6 7,8 2,8 0,7","T:0,0 8,0|4,0 4,8","U:1,0 1,6 3,8 6,8 8,6 8,0","V:0,0 4,8 8,0","W:0,0 2,8 5,2 8,8 10,0","X:0,0 8,8|8,0 0,8","Y:0,0 4,4 8,0|4,4 4,8","Z:0,0 8,0 0,8 8,8"};
  for(String form:caps){ArrayList<Ink.Stroke> glyph=new ArrayList<>();for(String path:form.substring(2).split("\\|")){Ink.Stroke stroke=new Ink.Stroke(true);for(String pair:path.split(" ")){String[] p=pair.split(",");stroke.add(Float.parseFloat(p[0])/12,Float.parseFloat(p[1])/12,1);}if(style==2)stroke=smooth(stroke,.14f,2);if(style==3)for(float[] p:stroke.points)p[0]*=.86f;glyph.add(stroke);}out.put(form.substring(0,1),glyph);}
  return out;
 }
 static Ink.Stroke smooth(Ink.Stroke input,float cut,int passes){Ink.Stroke s=input;for(int n=0;n<passes;n++){if(s.points.size()<3)return s;Ink.Stroke t=new Ink.Stroke(true);float[] first=s.points.get(0);t.add(first[0],first[1],first[2]);for(int i=1;i<s.points.size();i++){float[] a=s.points.get(i-1),b=s.points.get(i);t.add(a[0]*(1-cut)+b[0]*cut,a[1]*(1-cut)+b[1]*cut,1);t.add(a[0]*cut+b[0]*(1-cut),a[1]*cut+b[1]*(1-cut),1);}float[] last=s.points.get(s.points.size()-1);t.add(last[0],last[1],last[2]);s=t;}return s;}
 static PenScene child(char c){PenScene s=new PenScene();switch(c){
  case 'a':s.ellipse(4.2f,5,3.2f,3);s.line(7.4f,2.4f,7.7f,8);break;
  case 'b':s.line(1.3f,0,1.3f,8);s.bezier(1.3f,4,4,-.3f,10,3,7,6.8f);s.bezier(7,6.8f,5.8f,9,2.3f,8.6f,1.3f,7);break;
  case 'c':s.bezier(7.5f,2.8f,-1, -1, -1,11,7.5f,7.3f);break;
  case 'd':s.ellipse(4.2f,5,3.2f,3);s.line(7.4f,0,7.4f,8);break;
  case 'e':s.line(1,4.6f,7.7f,4.6f);s.bezier(7.7f,4.6f,7.4f,0,-.4f,.9f,1,6.2f);s.bezier(1,6.2f,2,9,5.6f,8.5f,7.7f,7);break;
  case 'f':s.bezier(2.5f,8,2.5f,1,2,-1,6.5f,.4f);s.line(.7f,3.5f,6.7f,3.5f);break;
  case 'g':s.ellipse(4.2f,5,3.2f,3);s.bezier(7.4f,2,7.7f,10,7.7f,13,2.1f,11.2f);break;
  case 'h':s.line(1.3f,0,1.3f,8);s.bezier(1.3f,4.2f,4,0,8.2f,1.1f,7.8f,8);break;
  case 'i':s.line(2.8f,2.8f,2.9f,8);s.ellipse(2.7f,.5f,.12f,.12f);break;
  case 'j':s.bezier(4.5f,3,4.7f,8,5.3f,13,1,10.8f);s.ellipse(4.4f,.5f,.12f,.12f);break;
  case 'k':s.line(1.3f,0,1.3f,8);s.line(7.2f,2.4f,1.5f,5.6f,7.6f,8);break;
  case 'l':s.bezier(2,0,2,4,1,9,4.5f,7.8f);break;
  case 'm':s.line(1,8,1,2.4f);s.bezier(1,4,2,1,5.8f,1.2f,5.8f,4.2f);s.line(5.8f,4.2f,5.8f,8);s.bezier(5.8f,4.2f,7,1,10.5f,1.5f,10.5f,4.3f);s.line(10.5f,4.3f,10.5f,8);break;
  case 'n':s.line(1.2f,8,1.2f,2.3f);s.bezier(1.2f,4,3,1,7.8f,1,7.8f,4.4f);s.line(7.8f,4.4f,7.8f,8);break;
  case 'o':s.ellipse(4.4f,5,3.5f,3);break;
  case 'p':s.line(1.2f,12,1.2f,2.4f);s.bezier(1.2f,3,4,-.6f,10,3,7.3f,6.8f);s.bezier(7.3f,6.8f,6,8.5f,2.8f,8.3f,1.2f,6.5f);break;
  case 'q':s.ellipse(4.2f,5,3.2f,3);s.line(7.4f,2.5f,7.5f,12);break;
  case 'r':s.line(1.2f,8,1.2f,2.4f);s.bezier(1.2f,4.5f,2.2f,1.5f,4.8f,1.4f,6.5f,3);break;
  case 's':s.bezier(7.5f,2.8f,1,-.2f,-.7f,4.4f,4.3f,5);s.bezier(4.3f,5,10.5f,5.7f,7.3f,10.6f,1,7.2f);break;
  case 't':s.bezier(3.6f,.5f,3.7f,7,2.6f,9,7,7.6f);s.line(.5f,3,7.2f,3);break;
  case 'u':s.bezier(1,2.3f,.2f,10,6.8f,10,7.4f,5.8f);s.line(7.4f,2.3f,7.4f,8);break;
  case 'v':s.line(1,2.2f,4.2f,8,7.9f,2.2f);break;
  case 'w':s.line(.5f,2.2f,2.8f,8,5.6f,3.5f,8.3f,8,10.7f,2.2f);break;
  case 'x':s.line(1,2.2f,7.8f,8);s.line(7.8f,2.2f,1,8);break;
  case 'y':s.bezier(1,2,2,8.8f,6.3f,9,7.8f,2);s.bezier(7.8f,2,7.8f,10,6.6f,13,1.9f,11);break;
  case 'z':s.line(1,2.3f,7.8f,2.3f,1,8,7.8f,8);break;
 }return s;}
}
