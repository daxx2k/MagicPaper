package com.davide.inkcompanion;
import java.util.*;

/** Splits long answers at word boundaries when a physical sheet is full. */
public final class NotebookReplyPage {
 public final List<Ink.Stroke> paths;
 public final String remaining;
 private NotebookReplyPage(List<Ink.Stroke> paths,String remaining){this.paths=paths;this.remaining=remaining;}
 public static NotebookReplyPage fit(String text,float width,float height,float top,int style,float size){
  List<Ink.Stroke> all=NotebookLettering.layout(text,width,height,top,style,size);
  if(all!=null)return new NotebookReplyPage(all,"");
  int low=0,high=text.length();
  while(low<high){
   int middle=(low+high+1)/2;
   if(NotebookLettering.layout(text.substring(0,middle),width,height,top,style,size)!=null)low=middle;
   else high=middle-1;
  }
  if(low==0)return new NotebookReplyPage(Collections.emptyList(),text);
  int split=low;
  if(low<text.length()){
   for(int i=low-1;i>0;i--)if(Character.isWhitespace(text.charAt(i))){split=i;break;}
  }
  String prefix=text.substring(0,split).trim(),rest=text.substring(split).trim();
  List<Ink.Stroke> paths=NotebookLettering.layout(prefix,width,height,top,style,size);
  return new NotebookReplyPage(paths==null?Collections.emptyList():paths,rest);
 }
}
