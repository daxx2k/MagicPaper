package com.davide.inkcompanion;
import java.util.*;
/** Bounded local body-height estimate. No extra OCR request or generated metadata. */
public final class NotebookHandwritingSize {
 private NotebookHandwritingSize(){}
 private static final java.util.concurrent.ConcurrentHashMap<Long,Float> UNITS=new java.util.concurrent.ConcurrentHashMap<>();
 private static float unitHeight(int cp,int style){
  long key=((long)style<<32)|cp;Float cached=UNITS.get(key);if(cached!=null)return cached;
  List<Ink.Stroke> glyph=NotebookLettering.layout(new String(Character.toChars(cp)),10000,10000,0,style,100);
  float unit=Float.NaN;
  if(glyph!=null&&!glyph.isEmpty()){float[] b=Ink.bounds(glyph);unit=(b[3]-b[1])/100;}
  UNITS.put(key,unit);return unit;
 }
 private static final class Mark {
  float left=Float.POSITIVE_INFINITY,top=Float.POSITIVE_INFINITY,right=Float.NEGATIVE_INFINITY,bottom=Float.NEGATIVE_INFINITY,length;
  int order;boolean straight,horizontal;
  float height(){return bottom-top;}float width(){return right-left;}float center(){return (top+bottom)/2;}
  void include(Mark b){left=Math.min(left,b.left);right=Math.max(right,b.right);top=Math.min(top,b.top);bottom=Math.max(bottom,b.bottom);order=Math.max(order,b.order);}
 }
 public static final class Measurement {
  private final List<Mark> marks;
  private Measurement(List<Mark> marks){this.marks=marks;}
 }
 public static Measurement measure(List<Ink.Stroke> strokes){
  ArrayList<Mark> all=new ArrayList<>();int order=0;
  for(Ink.Stroke stroke:strokes){
   if(stroke.ai||stroke.annotation||stroke.points.isEmpty())continue;
   Mark mark=new Mark();mark.order=order++;float[] previous=null;
   for(float[] point:stroke.points){
    mark.left=Math.min(mark.left,point[0]);mark.right=Math.max(mark.right,point[0]);
    mark.top=Math.min(mark.top,point[1]);mark.bottom=Math.max(mark.bottom,point[1]);
    if(previous!=null)mark.length+=Math.hypot(point[0]-previous[0],point[1]-previous[1]);previous=point;
   }
   mark.straight=mark.length<=Math.hypot(mark.width(),mark.height())*1.08f;
   mark.horizontal=mark.width()>Math.max(3,mark.height()*5)&&mark.straight;all.add(mark);
  }
  ArrayList<Mark> body=new ArrayList<>();
  for(Mark mark:all){
   if(mark.height()<3||mark.height()>450||mark.horizontal)continue;
   // Standalone diagonal operators and long horizontal rules are not letter bodies.
   if(mark.straight&&mark.width()>mark.height()*.2f&&mark.height()>mark.width()*.2f)continue;
   boolean plus=false;
   if(mark.straight&&mark.width()<mark.height()*.2f)for(Mark cross:all){
    if(cross.horizontal&&cross.left<mark.left&&cross.right>mark.right
     &&Math.abs(cross.center()-mark.center())<mark.height()*.2f&&cross.width()>mark.height()*.6f)plus=true;
   }
   if(!plus)body.add(mark);
  }
  return new Measurement(body);
 }
 public static float resolve(Measurement measurement,String recognized,int style){
  if(measurement==null||recognized==null)return Float.NaN;
  // Only letters/digits calibrate the font. Operators/punctuation never enter reference height.
  String[] lines=recognized.trim().split("\\R");String reference=lines[lines.length-1];
  int count=0;
  boolean hasLetters=false;
  for(int cp:reference.codePoints().toArray()){
   if(Character.isLetter(cp)){hasLetters=true;count++;}
   else if(Character.isDigit(cp))count++;
  }
  if(count==0)return Float.NaN;
  // Calibrate against a stable body glyph rather than the words or case chosen by OCR.
  float unit=unitHeight('3',style);
  if(hasLetters){
   unit=0;
   for(int cp:new int[]{'c','l','h','g','A'})unit=Math.max(unit,unitHeight(cp,style));
  }
  if(!Float.isFinite(unit)||unit<=.05f)return Float.NaN;
  List<Mark> marks=measurement.marks;if(marks.isEmpty())return Float.NaN;
  ArrayList<Float> heights=new ArrayList<>();for(Mark mark:marks)heights.add(mark.height());
  Collections.sort(heights);float typical=heights.get((heights.size()-1)/2);
  Mark anchor=null;
  for(Mark mark:marks)if(mark.height()>=typical*.45f&&mark.height()<=typical*1.8f&&(anchor==null||mark.order>anchor.order))anchor=mark;
  if(anchor==null)return Float.NaN;
  ArrayList<Mark> line=new ArrayList<>();
  for(Mark mark:marks)if(mark.height()>=typical*.45f&&mark.height()<=typical*1.8f&&Math.abs(mark.center()-anchor.center())<=Math.max(typical,mark.height())*.85f){
   Mark copy=new Mark();copy.include(mark);line.add(copy);
  }
  // Join overlapping strokes of one printed character; disconnected words remain independent.
  Collections.sort(line,Comparator.comparingDouble(m->m.left));ArrayList<Mark> groups=new ArrayList<>();
  for(Mark mark:line){
   if(!groups.isEmpty()&&mark.left<=groups.get(groups.size()-1).right+typical*.08f)groups.get(groups.size()-1).include(mark);
   else groups.add(mark);
  }
  if(groups.isEmpty()||groups.size()>count*3)return Float.NaN;
  if(groups.size()==1&&count>1&&groups.get(0).width()<groups.get(0).height()*1.2f)return Float.NaN;
  heights.clear();for(Mark group:groups)heights.add(group.height());Collections.sort(heights);
  float bodyHeight=heights.get((heights.size()-1)/2);
  float size=bodyHeight/unit;
  return Float.isFinite(size)&&size>=4&&size<=240?size:Float.NaN;
 }
}
