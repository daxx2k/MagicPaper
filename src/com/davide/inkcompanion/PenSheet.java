package com.davide.inkcompanion;
import android.content.Context;
import android.graphics.*;
import android.view.*;
/** The probe's bitmap and sample renderer, with page operations attached after rendering. */
abstract class PenSheet extends View {
 final FastPenBridge nativeInk;
 Bitmap bitmap; Canvas ink;
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Rect dirty=new Rect();
 boolean drawing;float lastX,lastY;
 PenSheet(Context context){
  super(context);setBackgroundColor(Color.WHITE);
  nativeInk=new FastPenBridge(new FastPenBridge.Sink(){
   public void sample(int action,float x,float y,float pressure,boolean eraser){accept(action,x,y,pressure,eraser);}
   public void stopped(String message){finishInterrupted();invalidate();}
  },PenTrace::note,context.getApplicationContext());
 }
 void accept(int action,float x,float y,float pressure,boolean eraser){
  if(action==MotionEvent.ACTION_DOWN&&!beginStroke(x,y,eraser))return;
  if(!drawing&&action!=MotionEvent.ACTION_DOWN)return;
  PenTrace.sample(this,bitmap,ink,action,x,y);
  drawSample(action,x,y,pressure,eraser);
  recordSample(action,x,y,pressure,eraser);
 }
 abstract boolean beginStroke(float x,float y,boolean eraser);
 abstract void recordSample(int action,float x,float y,float pressure,boolean eraser);
 abstract void finishInterrupted();
  void drawSample(int action,float x,float y,float pressure,boolean eraser){if(ink==null)return;
   if(action==MotionEvent.ACTION_DOWN){drawing=x>=0&&x<getWidth()&&y>=0&&y<getHeight();lastX=x;lastY=y;}if(!drawing)return;
   x=Math.max(0,Math.min(getWidth()-1,x));y=Math.max(0,Math.min(getHeight()-1,y));pen.setColor(eraser?Color.WHITE:Color.BLACK);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeWidth(eraser?28:3.4f*(.65f+.35f*pressure));ink.drawLine(lastX,lastY,x,y,pen);
   int padding=eraser?18:8;dirty.set((int)Math.min(lastX,x)-padding,(int)Math.min(lastY,y)-padding,(int)Math.max(lastX,x)+padding+1,(int)Math.max(lastY,y)+padding+1);dirty.intersect(0,0,getWidth(),getHeight());lastX=x;lastY=y;
   if(nativeInk.running)nativeInk.render(dirty);else invalidate(dirty);
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)drawing=false;
  }

 protected void onDraw(Canvas canvas){super.onDraw(canvas);if(bitmap!=null)canvas.drawBitmap(bitmap,0,0,null);}
}
