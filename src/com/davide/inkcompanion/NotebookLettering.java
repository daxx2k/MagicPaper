package com.davide.inkcompanion;
import java.util.*;
public final class NotebookLettering {
 private NotebookLettering(){}
 public static List<Ink.Stroke> layout(String text,float width,float height,float top,int style,float size){
  Map<String,List<Ink.Stroke>> alphabet=HandwritingStyles.make(style);
  ArrayList<Ink.Stroke> result=new ArrayList<>();
  float x=40,y=top,factor=size*1.35f;
  text=text.replace('\u2019','\'').replace('\u2018','\'').replace('\u201c','"').replace('\u201d','"').replace('\u2014','-').replace('\u2013','-').replace("\u2026","...");
  for(int cp:text.codePoints().toArray()){
   if(cp=='\n'){x=40;y+=size*1.5f;continue;}
   if(Character.isWhitespace(cp)){x+=size*.55f;continue;}
   String ch=new String(Character.toChars(cp));List<Ink.Stroke> glyph=alphabet.get(ch);
   if(glyph==null)glyph=alphabet.get(ch.toLowerCase(Locale.ROOT));
   if(glyph==null){
    String decomposed=java.text.Normalizer.normalize(ch,java.text.Normalizer.Form.NFD);
    String base=decomposed.substring(0,1);List<Ink.Stroke> plain=alphabet.get(base);
    if(plain==null)plain=alphabet.get(base.toLowerCase(Locale.ROOT));
    if(plain==null||decomposed.length()!=2)return null;
    char mark=decomposed.charAt(1);if(mark!='\u0300'&&mark!='\u0301')return null;
    glyph=new ArrayList<>(plain);float[] box=Ink.bounds(plain);float middle=(box[0]+box[2])/2;
    Ink.Stroke accent=new Ink.Stroke(true);
    if(mark=='\u0300')accent.add(middle-.08f,box[1]-.24f,1).add(middle+.04f,box[1]-.10f,1);
    else accent.add(middle+.08f,box[1]-.24f,1).add(middle-.04f,box[1]-.10f,1);
    glyph.add(accent);
   }
   float[] bounds=Ink.bounds(glyph);float advance=Ink.glyphAdvance(glyph,factor,size);
   if(x+advance>width-40){x=40;y+=size*1.5f;}
   if(y+(bounds[3]-bounds[1])*factor>height-35)return null;
   for(Ink.Stroke source:glyph){
    Ink.Stroke stroke=Ink.transform(source,x-bounds[0]*factor,y-bounds[1]*factor,factor);
    stroke.width=HandwritingStyles.weight(style);result.add(stroke);
   }
   x+=advance;
  }
  return result;
 }
}
