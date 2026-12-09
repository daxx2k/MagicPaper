package com.davide.inkcompanion;
import android.graphics.*;
import android.content.Context;
import android.os.*;
import android.view.MotionEvent;
import java.lang.reflect.*;

/** Independently implemented adapter for observed Viwoods framework signatures. */
final class FastPenBridge {
 interface Trace {void save(String step);}
 interface Sink {void sample(int action,float x,float y,float pressure,boolean eraser);void stopped(String message);}
 private final Handler ui=new Handler(Looper.getMainLooper());private final Sink sink;
 private Object setting,listener;private Class<?> api,listenerType;private Bitmap image;
 private int orientation,left,top,strokeLeft,strokeTop;private boolean configured,stroke,initialized;
 private final Context context;
 volatile boolean running;volatile long callbacks;long session;String detail="Android input";
 private final Runnable watchdog;
 private final Trace trace;private final java.util.HashSet<String> traced=new java.util.HashSet<>();
 FastPenBridge(Sink sink){this(sink,step->{},null);}
 FastPenBridge(Sink sink,Trace trace){this(sink,trace,null);}
 FastPenBridge(Sink sink,Trace trace,Context context){this.context=context;this.sink=sink;this.trace=trace;watchdog=()->{if(running&&callbacks==0){stop();detail="No native pen samples: Android fallback restored";this.sink.stopped(detail);}};}
 private Object call(String name,Class<?>[] types,Object... args)throws Exception{boolean first=traced.add(name);if(first)trace.save("Calling "+name);Object result=api.getMethod(name,types).invoke(setting,args);if(first)trace.save("Completed "+name);return result;}
 private void quiet(String name,Class<?>[] types,Object... args){try{call(name,types,args);}catch(Throwable ignored){}}
 boolean start(Bitmap bitmap,int orientation,int left,int top){
  stop();traced.clear();trace.save("Starting native setup");this.image=bitmap;this.orientation=orientation;this.left=left;this.top=top;callbacks=0;
  if(bitmap==null||bitmap.isRecycled()){detail="Drawing surface is not ready";return false;}
  try{
   for(String base:new String[]{"android.os.enote.","android.p000os.enote.","android.p001os.enote.","android.p002os.enote."})try{trace.save("Binding "+base+"ENoteSetting");api=Class.forName(base+"ENoteSetting");listenerType=Class.forName(base+"ENoteWritingInputListener");trace.save("Calling ENoteSetting.getInstance");setting=api.getMethod("getInstance").invoke(null);break;}catch(ReflectiveOperationException absent){setting=null;}
   if(setting==null)throw new ClassNotFoundException("Viwoods ENote interfaces unavailable");
   if(context==null)throw new IllegalStateException("Application context required before native setup");
   call("setApplicationContext",new Class[]{Context.class},context.getApplicationContext());
   Object ready=call("initWriting",new Class[]{});
   if(Boolean.FALSE.equals(ready)||(ready instanceof Number&&((Number)ready).intValue()<0))throw new IllegalStateException("Viwoods initWriting failed: "+ready);
   initialized=true;
   final long current=++session;
   listener=Proxy.newProxyInstance(listenerType.getClassLoader(),new Class[]{listenerType},(proxy,method,args)->{
    if(method.getDeclaringClass()==Object.class){if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);if(method.getName().equals("equals"))return proxy==args[0];return "MagicPencilPenListener";}
    if(method.getName().equals("onInput")&&args!=null&&args.length==8){final int x=((Number)args[0]).intValue(),y=((Number)args[1]).intValue(),p=((Number)args[2]).intValue(),tool=((Number)args[4]).intValue(),action=((Number)args[5]).intValue(),buttons=((Number)args[7]).intValue();ui.post(()->{if(running&&current==session)input(x,y,p,tool,action,buttons);});}return null;
   });
   configured=true;
   call("setWritingJavaBitmap",new Class[]{Bitmap.class,int.class,int.class,int.class},bitmap,orientation,left,top);
   call("setWritingJavaBackgroundBitmap",new Class[]{Bitmap.class,int.class,int.class,int.class},bitmap,orientation,left,top);
   call("setWritingInputlistener",new Class[]{listenerType},listener);
   quiet("setWritingInputJumpPointCount",new Class[]{int.class},1);quiet("setRenderWritingDelayCount",new Class[]{int.class},0);
   running=true;call("setWritingEnabled",new Class[]{boolean.class},true);
   trace.save("Native input enabled; waiting for first pen sample");
   detail="Viwoods fast pen active";return true;
  }catch(Throwable error){String cause=root(error);stop();detail="Native unavailable: "+cause;return false;}
 }
 private void input(int x,int y,int pressure,int tool,int rawAction,int buttons){
  int action=rawAction;if(action==MotionEvent.ACTION_HOVER_MOVE&&(stroke||pressure>0))action=stroke?MotionEvent.ACTION_MOVE:MotionEvent.ACTION_DOWN;
  if(action!=MotionEvent.ACTION_DOWN&&action!=MotionEvent.ACTION_MOVE&&action!=MotionEvent.ACTION_UP&&action!=MotionEvent.ACTION_CANCEL)return;
  try{
   if(action==MotionEvent.ACTION_DOWN){stroke=true;strokeLeft=left;strokeTop=top;call("onWritingStart",new Class[]{});call("setWritingJavaBitmap",new Class[]{Bitmap.class,int.class,int.class,int.class},image,orientation,strokeLeft,strokeTop);}
   if(!stroke)return;callbacks++;ui.removeCallbacks(watchdog);
   sink.sample(action,x-strokeLeft,y-strokeTop,Math.max(.2f,Math.min(1.5f,pressure/1024f)),tool==MotionEvent.TOOL_TYPE_ERASER||(buttons&MotionEvent.BUTTON_STYLUS_PRIMARY)!=0);
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){call("onWritingEnd",new Class[]{});stroke=false;}
  }catch(Throwable error){String cause=root(error);stop();detail="Native stopped: "+cause;sink.stopped(detail);}
 }
 void render(Rect local){if(!running||local.isEmpty())return;Rect screen=new Rect(local);screen.offset(strokeLeft,strokeTop);try{call("renderWriting",new Class[]{Rect.class},screen);}catch(Throwable e){String cause=root(e);stop();detail="Native refresh failed: "+cause;sink.stopped(detail);}}
 void stop(){running=false;session++;ui.removeCallbacks(watchdog);stroke=false;if(setting!=null&&configured){quiet("setWritingInputlistener",new Class[]{listenerType},new Object[]{null});quiet("setWritingEnabled",new Class[]{boolean.class},false);quiet("onWritingEnd",new Class[]{});quiet("releaseWritingJavaBitmap",new Class[]{});quiet("releaseWritingJavaBackgroundBitmap",new Class[]{});}if(setting!=null&&initialized){quiet("exitWriting",new Class[]{});}initialized=false;configured=false;image=null;listener=null;}
 private String root(Throwable e){while(e.getCause()!=null)e=e.getCause();return e.getClass().getSimpleName()+(e.getMessage()==null?"":": "+e.getMessage());}
}
