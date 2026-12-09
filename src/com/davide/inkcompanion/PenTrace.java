package com.davide.inkcompanion;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.MediaStore;
import android.view.View;
import org.json.*;
import java.io.*;
/** Bounded diagnostic metadata. Page images and API credentials are never collected. */
public final class PenTrace {
 private static final JSONArray events=new JSONArray();
 private static int moves;
 public static synchronized void note(String step){
  try{JSONObject e=new JSONObject();e.put("ms",SystemClock.uptimeMillis());e.put("step",step);add(e);}catch(JSONException ignored){}
 }
 private static void add(JSONObject event){
  if(events.length()>=160)events.remove(0);
  events.put(event);
 }
 public static synchronized void sample(View view,Bitmap image,Canvas canvas,int action,float x,float y){
  if(action==2&&++moves%32!=0)return;
  try{
   JSONObject e=new JSONObject();int[] origin=new int[2];view.getLocationOnScreen(origin);
   Matrix matrix=new Matrix();canvas.getMatrix(matrix);float[] values=new float[9];matrix.getValues(values);
   JSONArray transform=new JSONArray();for(float value:values)transform.put(value);
   e.put("ms",SystemClock.uptimeMillis());e.put("view",view.getClass().getName());
   e.put("action",action);e.put("x",x);e.put("y",y);
   e.put("origin_x",origin[0]);e.put("origin_y",origin[1]);
   e.put("width",view.getWidth());e.put("height",view.getHeight());
   e.put("bitmap_width",image.getWidth());e.put("bitmap_height",image.getHeight());
   e.put("canvas_matrix",transform);e.put("canvas_clip",canvas.getClipBounds().toShortString());
   e.put("hardware_view",view.isHardwareAccelerated());e.put("orientation",view.getResources().getConfiguration().orientation);
   add(e);
  }catch(JSONException ignored){}
 }
 public static void export(Context context){
  final String data;
  synchronized(PenTrace.class){
   try{JSONObject report=new JSONObject();report.put("format","magic-pencil-pen-trace-v1");report.put("model",Build.MODEL);report.put("firmware",Build.DISPLAY);report.put("events",new JSONArray(events.toString()));data=report.toString(2);}catch(JSONException error){return;}
  }
  new Thread(()->{
   ContentResolver resolver=context.getContentResolver();android.net.Uri uri=null;
   try{
    ContentValues values=new ContentValues();
    values.put(MediaStore.Downloads.DISPLAY_NAME,"MagicPencil-pen-trace-"+System.currentTimeMillis()+".json");
    values.put(MediaStore.Downloads.MIME_TYPE,"application/json");values.put(MediaStore.Downloads.RELATIVE_PATH,"Download");
    values.put(MediaStore.Downloads.IS_PENDING,1);
    uri=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
    if(uri==null)throw new IOException("No download destination");
    try(OutputStream out=resolver.openOutputStream(uri)){if(out==null)throw new IOException("No output stream");out.write(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    values.clear();values.put(MediaStore.Downloads.IS_PENDING,0);resolver.update(uri,values,null,null);
    new Handler(Looper.getMainLooper()).post(()->android.widget.Toast.makeText(context,"Pen diagnostic saved in Download",android.widget.Toast.LENGTH_LONG).show());
   }catch(Exception error){
    if(uri!=null)try{resolver.delete(uri,null,null);}catch(Exception ignored){}
    new Handler(Looper.getMainLooper()).post(()->android.widget.Toast.makeText(context,"Pen diagnostic could not be saved",android.widget.Toast.LENGTH_LONG).show());
   }
  },"PenDiagnosticExport").start();
 }
}
