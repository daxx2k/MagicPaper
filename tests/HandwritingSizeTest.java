package com.davide.inkcompanion;
import java.util.*;
public final class HandwritingSizeTest {
 static int checks;
 static void check(boolean b,String message){checks++;if(!b)throw new AssertionError(message);}
 static void near(float a,float b,String message){check(Float.isFinite(a)&&Math.abs(a-b)<b*.05f,message+": "+a+" expected "+b);}
 static List<Ink.Stroke> hand(float height){
  List<Ink.Stroke> ink=new ArrayList<>();
  for(int i=0;i<4;i++){float x=40+i*height*1.2f;
   ink.add(new Ink.Stroke(false).add(x+height*.7f,100,1).add(x,100+height*.1f,1).add(x,100+height*.8f,1).add(x+height*.7f,100+height,1));
  }
  return ink;
 }
 static float size(List<Ink.Stroke> ink,String text,int style){return NotebookHandwritingSize.resolve(NotebookHandwritingSize.measure(ink),text,style);}
 static float glyphHeight(String ch,int style,float size){float[] b=Ink.bounds(NotebookLettering.layout(ch,10000,10000,0,style,size));return b[3]-b[1];}
 public static void main(String[] args){
  for(int style=0;style<4;style++)for(float height:new float[]{8,15,25,50,90}){
   List<Ink.Stroke> ink=hand(height);float initial=size(ink,"cccc",style);
   float tallest=0;
   for(String glyph:new String[]{"c","l","h","g","A"})tallest=Math.max(tallest,glyphHeight(glyph,style,initial));
   near(tallest,height,"representative letter height font "+style);
   near(size(ink,"Bello!",style),size(ink,"SI BELLO!",style),"same ink keeps size across transcriptions");
   ink.add(new Ink.Stroke(false).add(900,0,1).add(900,500,1));
   ink.add(new Ink.Stroke(false).add(750,250,1).add(990,250,1));
   ink.add(new Ink.Stroke(false).add(10,700,1).add(990,700,1));
   ink.add(new Ink.Stroke(false).add(600,20,1).add(800,600,1));
   near(size(ink,"cccc + / = ?",style),initial,"large operators do not inflate size");
   ink.add(new Ink.Stroke(false).add(600,20,1).add(500,40,1).add(500,500,1).add(600,520,1));
   near(size(ink,"cccc ( )",style),initial,"isolated tall curved symbols do not inflate size");
   check(Float.isNaN(size(ink,"+ / = ?",style)),"symbols-only input cannot establish size");
  }
  List<Ink.Stroke> digits=hand(18);float digitSize=size(digits,"3333",0);
  near(glyphHeight("3",0,digitSize),18,"digits accepted as sizing references");
  List<Ink.Stroke> small=hand(15);near(size(small,"cccc",0)*2,size(hand(30),"cccc",0),"small-to-large responds immediately");
  Ink.Stroke ignored=new Ink.Stroke(true).add(0,0,1).add(0,600,1);small.add(ignored);
  ignored=new Ink.Stroke(false).add(0,0,1).add(0,600,1);ignored.annotation=true;small.add(ignored);
  near(size(small,"cccc",0),size(hand(15),"cccc",0),"AI and annotations excluded");
  check(Float.isNaN(size(Collections.emptyList(),"ciao",0)),"empty fallback");
  check(Float.isNaN(size(hand(15),"",0)),"unreadable fallback");
  // Supported font changes must not make the output larger than the input word height.
  for(int style=0;style<4;style++)for(float em:new float[]{12,24,48})for(String text:new String[]{"ciao","come stai","hello","123","oggi piove"}){
   List<Ink.Stroke> ink=NotebookLettering.layout(text,10000,10000,100,style,em);for(Ink.Stroke s:ink)s.ai=false;
   float matched=size(ink,text,style);
   if(Float.isFinite(matched)){
    float[] in=Ink.bounds(ink),out=Ink.bounds(NotebookLettering.layout(text,10000,10000,100,style,matched));
    check(out[3]-out[1]<=(in[3]-in[1])*1.3f,"no whole-row inflation for "+text+" font "+style);
   }
  }
  String remaining="Hello friend ".repeat(60);int pages=0;
  while(!remaining.isEmpty()){
   NotebookReplyPage page=NotebookReplyPage.fit(remaining,1000,650,28,1,100);
   check(!page.paths.isEmpty()&&page.remaining.length()<remaining.length(),"matched-size pagination progresses");
   check(Ink.bounds(page.paths)[3]<=615.01f,"page bounds");remaining=page.remaining;if(++pages>100)throw new AssertionError("pagination loop");
  }
  List<Ink.Stroke> benchmark=hand(18);
  for(int i=0;i<50;i++)size(benchmark,"cccc",1);
  long start=System.nanoTime();for(int i=0;i<1000;i++)size(benchmark,"cccc",1);
  System.out.println("Local size matching host average: "+((System.nanoTime()-start)/1000000.0/1000)+" ms; tablet timing unmeasured");
  System.out.println("HandwritingSizeTest: "+checks+" checks passed");
 }
}
