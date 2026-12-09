package com.davide.inkcompanion;
import java.util.*;

public class RasterDetailTest {
 static int checks;
 static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
 static int[] white(int width,int height){int[] pixels=new int[width*height];Arrays.fill(pixels,0xffffffff);return pixels;}
 static boolean near(List<Ink.Stroke> paths,float x,float y,float tolerance){
  for(Ink.Stroke path:paths)for(float[] point:path.points)if(Math.hypot(point[0]-x,point[1]-y)<=tolerance)return true;
  return false;
 }
 public static void main(String[] args){
  int w=96;int[] pixels=white(w,w);
  for(int x=5;x<=70;x++)pixels[40*w+x]=0xff111111;
  for(int y=37;y<=40;y++)pixels[y*w+40]=0xff111111;
  List<Ink.Stroke> paths=NotebookDrawing.trace(pixels,w,w);
  check(near(paths,40*900f/w,37*900f/w,.1f),"A short branch attached to a long contour must not disappear");
  w=160;pixels=white(w,w);
  for(int row=0;row<13;row++)for(int column=0;column<12;column++)for(int x=0;x<8;x++)pixels[(4+row*12)*w+4+column*12+x]=0xff111111;
  paths=NotebookDrawing.trace(pixels,w,w);
  check(paths.size()==156,"All 156 disconnected contours survive; no silent top-120 truncation");
  for(int row=0;row<13;row++)for(int column=0;column<12;column++)
   check(near(paths,(4+column*12)*900f/w,(4+row*12)*900f/w,.1f),"Each contour retains its first endpoint");
  w=96;pixels=white(w,w);for(int x=20;x<=50;x++)pixels[30*w+x]=0xffc8c8c8;
  check(!NotebookDrawing.trace(pixels,w,w).isEmpty(),"Light graphite lines remain visible");
  pixels=white(w,w);pixels[40*w+40]=0xff111111;
  check(!NotebookDrawing.trace(pixels,w,w).isEmpty(),"Isolated ink dots such as pupils are retained");
  pixels=white(w,w);
  for(int x=10;x<=70;x++){pixels[10*w+x]=0xff111111;pixels[70*w+x]=0xff111111;}
  for(int y=10;y<=70;y++){pixels[y*w+10]=0xff111111;pixels[y*w+70]=0xff111111;}
  paths=NotebookDrawing.trace(pixels,w,w);boolean closed=false;
  for(Ink.Stroke path:paths){float[] a=path.points.get(0),b=path.points.get(path.points.size()-1);if(Math.hypot(a[0]-b[0],a[1]-b[1])<.001)closed=true;}
  check(closed,"Simplification preserves closed contours");
  pixels=white(256,256);
  for(int y=2;y<254;y+=3)for(int x=2;x<254;x+=3)pixels[y*256+x]=0xff000000;
  boolean rejected=false;
  try{NotebookDrawing.trace(pixels,256,256);}catch(IllegalArgumentException error){rejected=error.getMessage().startsWith("Drawing contains");}
  check(rejected,"Oversized geometry must fail explicitly rather than silently remove contours");
  System.out.println("Raster detail checks passed: "+checks);
 }
}
