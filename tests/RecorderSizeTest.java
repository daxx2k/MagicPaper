package com.davide.magicpencil.pentest;
import android.content.Context;
import com.davide.inkcompanion.Ink;
import java.io.*;import java.nio.file.*;import java.util.*;import java.lang.reflect.*;import java.util.concurrent.*;
public class RecorderSizeTest {
 static int checks;
 static void check(boolean b,String message){checks++;if(!b)throw new AssertionError(message);}
 static void mark(StrokeRecorder r,float x,float y,float size,boolean eraser,int width){
  r.sample(0,x,y,1,eraser,width,1920);r.sample(1,x+size,y+size,1,eraser,width,1920);
 }
 public static void main(String[] args)throws Exception{
  StrokeRecorder r=new StrokeRecorder(new Context(Files.createTempDirectory("size-recorder").toFile()));
  try{
   mark(r,100,100,80,false,1440);r.acknowledge(r.strokeCount(),"[]");
   mark(r,144,288,28.8f,false,1440);
   List<Ink.Stroke> ink=r.latestUserInk();check(ink.size()==1,"Only latest unanswered handwriting");
   float[] box=Ink.bounds(ink);check(Math.abs(box[0]-100)<.001&&Math.abs(box[1]-200)<.001&&Math.abs(box[3]-220)<.001,"Width-normalized physical geometry");
   Ink.Stroke artwork=new Ink.Stroke(true).add(400,400,1).add(700,700,1);artwork.pencil=true;r.addAi(artwork,1440,1920);
   mark(r,650,650,20,false,1440);
   check(r.latestUserInk().size()==1,"AI and annotation excluded");
   mark(r,145,289,28,true,1440);check(r.latestUserInk().isEmpty(),"Erased handwriting and eraser excluded");
   r.newPage();mark(r,100,200,20,false,1000);ink=r.latestUserInk();box=Ink.bounds(ink);
   check(Math.abs(box[3]-220)<.001,"Same geometry at another screen width");
   r.acknowledge(r.strokeCount(),"[]");check(r.latestUserInk().isEmpty(),"Accepted request cannot influence the next size");
  }finally{Field f=StrokeRecorder.class.getDeclaredField("writer");f.setAccessible(true);r.close();check(((ExecutorService)f.get(r)).awaitTermination(5,TimeUnit.SECONDS),"Storage flushed");}
  System.out.println("RecorderSizeTest: "+checks+" checks passed");
 }
}
