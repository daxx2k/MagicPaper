package com.davide.magicpencil.pentest;
import android.content.Context;
import com.davide.inkcompanion.Ink;
import java.io.*;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import org.json.*;

public class RecorderAnnotationTest {
 static int checks;
 static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
 static void close(StrokeRecorder recorder)throws Exception{
  Field f=StrokeRecorder.class.getDeclaredField("writer");f.setAccessible(true);
  ExecutorService writer=(ExecutorService)f.get(recorder);recorder.close();
  check(writer.awaitTermination(5,TimeUnit.SECONDS),"Stored annotation flush completes");
 }
 static void mark(StrokeRecorder recorder,float x,float y){
  recorder.sample(0,x,y,1,false,1440,1920);recorder.sample(1,x+20,y+20,1,false,1440,1920);
 }
 static Ink.Stroke picture(float y){
  Ink.Stroke p=new Ink.Stroke(true);p.pencil=true;
  return p.add(200,y,1).add(600,y,1).add(600,y+300,1).add(200,y+300,1);
 }
 public static void main(String[] args)throws Exception{
  File directory=Files.createTempDirectory("magic-pencil-annotation-").toFile();Context context=new Context(directory);
  StrokeRecorder recorder=new StrokeRecorder(context);recorder.addAi(picture(200),1440,1920);
  mark(recorder,300,300);
  check(recorder.hasPendingAnnotations(),"Sketch marks are classified after pen-up");
  check(recorder.latestBounds(1440,1920)==null,"Free drawing cannot trigger an automatic request");
  check(recorder.latestBounds(1440,1920,true)[1]==276,"Explicit action can select those marks");
  mark(recorder,330,330);
  check(recorder.latestBounds(1440,1920)==null,"Repeated marks retain classification with cached bounds");
  check(recorder.undo()&&recorder.hasPendingAnnotations(),"Undo removes one mark and preserves the earlier annotation");
  close(recorder);
  File[] files=new File(directory,"pen-sessions").listFiles((dir,name)->name.endsWith(".json"));
  JSONObject data=new JSONObject(new String(Files.readAllBytes(files[0].toPath()),"UTF-8"));
  check(data.getJSONArray("strokes").getJSONObject(1).getBoolean("annotation"),"Classification is persisted");
  recorder=new StrokeRecorder(context);
  check(recorder.hasPendingAnnotations()&&recorder.latestBounds(1440,1920)==null,"Restart does not turn annotations into requests");
  mark(recorder,50,750);
  check(recorder.latestBounds(1440,1920)[1]==726,"Writing outside artwork stays a request");
  recorder.addAi(picture(1100),1440,1920);recorder.acknowledge(recorder.strokeCount(),"[]");
  mark(recorder,300,850);
  check(recorder.latestBounds(1440,1920)!=null,"Gap between separate drawings is not classified as artwork");
  recorder.acknowledge(recorder.strokeCount(),"[]");mark(recorder,300,1200);
  check(recorder.hasPendingAnnotations()&&recorder.latestBounds(1440,1920)==null,"New drawing refreshes cached regions");
  recorder.newPage();mark(recorder,300,300);
  check(!recorder.hasPendingAnnotations()&&recorder.latestBounds(1440,1920)!=null,"New page has no stale artwork regions");
  recorder.clear();
  Ink.Stroke text=new Ink.Stroke(true).add(200,200,1).add(600,500,1);recorder.addAi(text,1440,1920);mark(recorder,300,300);
  check(!recorder.hasPendingAnnotations(),"AI handwriting is not mistaken for an illustration");
  close(recorder);
  System.out.println("Recorder annotation checks passed: "+checks);
 }
}
