package com.davide.inkcompanion;
import java.util.*;
/** User pen marks on an AI illustration are annotations, not a fresh API command. */
final class DrawingAnnotations {
 static boolean onArtwork(Ink.Stroke input,List<Ink.Stroke> page){
  if(input==null||input.ai||input.points.isEmpty())return false;
  ArrayList<Ink.Stroke> group=new ArrayList<>();
  for(Ink.Stroke stroke:page){if(stroke.ai&&stroke.pencil)group.add(stroke);else if(!group.isEmpty()){if(inside(input,Ink.bounds(group)))return true;group.clear();}}
  return !group.isEmpty()&&inside(input,Ink.bounds(group));
 }
 static boolean inside(Ink.Stroke input,float[] box){
  if(box[2]-box[0]<35||box[3]-box[1]<35)return false;int contained=0;
  for(float[] p:input.points)if(p[0]>=box[0]-18&&p[0]<=box[2]+18&&p[1]>=box[1]-18&&p[1]<=box[3]+18)contained++;
  return contained>=Math.ceil(input.points.size()*.7);
 }
}
