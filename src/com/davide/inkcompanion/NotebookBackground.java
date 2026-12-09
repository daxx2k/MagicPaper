package com.davide.inkcompanion;
import android.graphics.*;
public final class NotebookBackground {
 private NotebookBackground(){}
 public static void draw(Canvas canvas,int kind,int width,int height){
  canvas.drawColor(Color.WHITE);
  float scale=Math.max(1,width)/1000f;
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  for(PaperDesign.Rule rule:PaperDesign.rules(kind,1000,height/scale)){
   paint.setColor(Color.rgb(rule.gray,rule.gray,rule.gray));
   paint.setStrokeWidth(rule.width*scale);
   canvas.drawLine(rule.x1*scale,rule.y1*scale,rule.x2*scale,rule.y2*scale,paint);
  }
 }
}
