package com.davide.magicpencil.pentest;
import java.io.*;import java.nio.file.*;import java.lang.reflect.*;import java.util.*;import java.util.concurrent.*;import org.json.*;
import android.content.Context;
public class RecorderStorageTest {
 static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
 static ExecutorService writer(StrokeRecorder recorder)throws Exception{Field f=StrokeRecorder.class.getDeclaredField("writer");f.setAccessible(true);return (ExecutorService)f.get(recorder);}
 static void close(StrokeRecorder recorder)throws Exception{ExecutorService writer=writer(recorder);recorder.close();check(writer.awaitTermination(5,TimeUnit.SECONDS),"Writer completion");}
 static void pen(StrokeRecorder recorder,float x,boolean eraser){recorder.sample(0,x,20,1,eraser,1440,1660);recorder.sample(1,x+10,30,1,eraser,1440,1660);}
 static File[] files(File directory){File[] files=new File(directory,"pen-sessions").listFiles((d,n)->n.endsWith(".json"));Arrays.sort(files,Comparator.comparing(File::getName));return files;}
 static JSONObject read(File file)throws Exception{return new JSONObject(new String(Files.readAllBytes(file.toPath()),"UTF-8"));}
 public static void main(String[] args)throws Exception{
  File directory=Files.createTempDirectory("magic-pencil-recorder-").toFile();Context context=new Context(directory);
  StrokeRecorder recorder=new StrokeRecorder(context);
  CountDownLatch release=new CountDownLatch(1);
  writer(recorder).submit(()->{try{release.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}});
  pen(recorder,10,false);
  check(recorder.bottom(1440,1920)==30,"Full-screen height preserves existing handwriting proportions");
  check(recorder.bottom(720,960)==15,"Width changes scale both axes consistently");
  check(recorder.latestBounds(1440,1920)[3]==54,"New-input crop preserves its position on taller paper");
  check(recorder.latestBounds(1440,1660)!=null,"First message selected");
  recorder.acknowledge(recorder.strokeCount(),"[1]");
  check(recorder.latestBounds(1440,1660)==null,"Answered writing excluded");
  pen(recorder,500,false);
  check(recorder.latestBounds(1440,1660)[0]==476,"New input selected independently of old text position");
  check(recorder.undo(),"Undo new input");
  check(recorder.latestBounds(1440,1660)==null,"Undo restores input boundary");
  com.davide.inkcompanion.Ink.Stroke ai=new com.davide.inkcompanion.Ink.Stroke(true);ai.pencil=true;ai.add(1,2,1).add(3,4,1);
  recorder.addAi(Arrays.asList(ai,ai),1440,1660);
  check(recorder.undo(),"Undo AI group");recorder.addAi(ai,1440,1660);
  recorder.newPage();recorder.setPaperStyle(3);pen(recorder,200,false);pen(recorder,200,true);check(recorder.undo(),"Undo eraser");
  release.countDown();close(recorder);
  File[] pages=files(directory);check(pages.length==2,"New page archives the old page");
  JSONArray previous=read(pages[0]).getJSONArray("strokes"),latest=read(pages[1]).getJSONArray("strokes");
  check(previous.length()==2&&previous.getJSONObject(1).getBoolean("ai"),"Queued archive retains complete prior page");
  check(previous.getJSONObject(1).getBoolean("pencil"),"Pencil brush survives archived artwork");
  check(latest.length()==1&&latest.getJSONObject(0).getJSONArray("samples").getJSONArray(0).getDouble(1)==200,"Queued snapshots target their own file");
  StrokeRecorder restored=new StrokeRecorder(context);check(restored.savedStrokes==1,"Reload new page");
  check(restored.answeredThrough==0,"New page input boundary reset");check(restored.conversationState.equals("[1]"),"History retained across pages");
  float[] latestBounds=restored.latestBounds(1440,1660);
  check(latestBounds!=null&&latestBounds[0]==176,"Latest crop excludes old writing");
  restored.clear();close(restored);
  StrokeRecorder loaded=new StrokeRecorder(context);check(loaded.paperStyle==3,"Paper style restored");close(loaded);
  StrokeRecorder empty=new StrokeRecorder(context);check(empty.savedStrokes==0,"Empty page stays empty");check(!empty.undo(),"Empty undo");close(empty);

  File legacyDirectory=Files.createTempDirectory("magic-pencil-legacy-").toFile();
  File legacySessions=new File(legacyDirectory,"pen-sessions");check(legacySessions.mkdir(),"Legacy storage");
  JSONObject legacyPage=read(pages[0]);legacyPage.remove("answered_through");legacyPage.remove("conversation");
  Files.write(new File(legacySessions,"strokes-1.json").toPath(),legacyPage.toString().getBytes("UTF-8"));
  StrokeRecorder legacy=new StrokeRecorder(new Context(legacyDirectory));
  check(legacy.answeredThrough==2,"Older page boundary follows its last AI path");
  check(legacy.latestBounds(1440,1660)==null,"Older answered ink is excluded after upgrade");
  close(legacy);
  System.out.println("Recorder storage checks passed: background ordering, page archive, grouped AI undo, eraser undo, reload and clear.");
 }
}
