package com.davide.inkcompanion;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
/** Approved pencil controls drawn into the existing page bitmap. */
public final class NotebookCorners {
 private static final float ICON_SIZE=1.3f;
 private NotebookCorners(){}
 public static void draw(Canvas canvas,int width,int height){
  float scale=Math.max(1,width)/1000f;
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setColor(Color.rgb(84,81,75));
  paint.setAlpha(128);
  paint.setStrokeCap(Paint.Cap.ROUND);
  for(Ink.Stroke stroke:PaperDesign.icons(1000,height/scale).ink){
   boolean right=stroke.points.get(0)[0]>500;
   paint.setStrokeWidth(stroke.width*scale*ICON_SIZE);
   for(int i=1;i<stroke.points.size();i++){
    float[] first=stroke.points.get(i-1),last=stroke.points.get(i);
    float anchorX=right?width:0;
    canvas.drawLine(anchorX+(first[0]*scale-anchorX)*ICON_SIZE,height+(first[1]*scale-height)*ICON_SIZE,
     anchorX+(last[0]*scale-anchorX)*ICON_SIZE,height+(last[1]*scale-height)*ICON_SIZE,paint);
   }
  }
 }
 public static int hit(float x,float y,int width,int height){
  if(x<0||y<0||x>=width||y>=height)return 0;
  float scale=Math.max(1,width)/1000f;
  float logicalX=x/scale,logicalHeight=height/scale;
  logicalX=logicalX<500?logicalX/ICON_SIZE:1000+(logicalX-1000)/ICON_SIZE;
  return PaperDesign.corner(logicalX,logicalHeight+(y/scale-logicalHeight)/ICON_SIZE,1000,logicalHeight);
 }
 /** Returns -1 for handwriting, 0 for a consumed gesture, or a corner action. */
 public static final class Tap {
  private final float slop;
  private boolean tracking;
  private int target;
  private float startX,startY;
  private long startedAt;
  public Tap(float slop){this.slop=slop;}
  /** Returns -1 for page input, 0 for consumed input, or the activated corner. */
  public int input(int action,float x,float y,boolean eraser,int width,int height,long time){
   if(action==0){
    target=eraser?0:hit(x,y,width,height);
    tracking=target!=0;startX=x;startY=y;startedAt=time;
   }
   if(!tracking)return -1;
   if(action==3||action==5||action==6){tracking=false;target=0;return 0;}
   if(Math.hypot(x-startX,y-startY)>slop)target=0;
   if(action==1){
    tracking=false;long elapsed=time-startedAt;
    return elapsed>=0&&elapsed<=650?target:0;
   }
   return 0;
  }
 }
}
