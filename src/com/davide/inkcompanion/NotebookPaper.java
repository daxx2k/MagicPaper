package com.davide.inkcompanion;
import android.graphics.*;
public final class NotebookPaper {
 private NotebookPaper(){}
 public static void draw(Canvas canvas,int kind,int width,int height,int top,boolean footer){
  canvas.drawColor(Color.WHITE);
  float scale=Math.max(1,width)/1000f;Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  canvas.save();canvas.scale(scale,scale);canvas.translate(0,-top/scale);
  for(PaperDesign.Rule rule:PaperDesign.rules(kind,1000,(height+top)/scale)){
   paint.setColor(Color.rgb(rule.gray,rule.gray,rule.gray));paint.setStrokeWidth(rule.width);
   canvas.drawLine(rule.x1,rule.y1,rule.x2,rule.y2,paint);
  }
  canvas.restore();
  if(!footer)return;
  canvas.save();canvas.scale(scale,scale);paint.setColor(Color.rgb(84,81,75));paint.setStrokeCap(Paint.Cap.ROUND);
  for(Ink.Stroke stroke:PaperDesign.icons(1000,height/scale).ink){
   paint.setStrokeWidth(stroke.width);
   for(int i=1;i<stroke.points.size();i++){
    float[] a=stroke.points.get(i-1),b=stroke.points.get(i);canvas.drawLine(a[0],a[1],b[0],b[1],paint);
   }
  }
  canvas.restore();
 }
 public static int corner(float x,float y,int width,int height){
  float scale=Math.max(1,width)/1000f;return PaperDesign.corner(x/scale,y/scale,1000,height/scale);
 }
}
