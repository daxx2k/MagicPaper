package com.davide.inkcompanion;
import java.io.*;
import java.util.*;
import java.text.Normalizer;
import org.json.*;
/** Produces preview data using production vector fonts, paper rules and pen paths. */
public class PreviewNotebook {
 static int currentStyle;
 static void text(PenScene out,Map<String,List<Ink.Stroke>> font,String text,float x,float y,float size){
  float left=x;
  for(int cp:text.codePoints().toArray()){if(cp=='\n'){x=left;y+=size*1.75f;continue;}if(Character.isWhitespace(cp)){x+=size*.55f;continue;}
   String ch=new String(Character.toChars(cp));List<Ink.Stroke> glyph=font.get(ch);String norm=Normalizer.normalize(ch,Normalizer.Form.NFD);if(glyph==null)glyph=font.get(norm.substring(0,1));if(glyph==null)glyph=font.get(norm.substring(0,1).toLowerCase(Locale.ROOT));if(glyph==null)continue;
   float scale=size*1.35f;float[] b=Ink.bounds(glyph);float baseline=currentStyle==1?(float)Math.sin(x*.14)*size*.035f:0;for(Ink.Stroke source:glyph){Ink.Stroke path=Ink.transform(source,x-b[0]*scale,y+baseline,scale);path.width=HandwritingStyles.weight(currentStyle);out.ink.add(path);}x+=Ink.glyphAdvance(glyph,scale,size);
   if(norm.length()>1){Ink.Stroke mark=new Ink.Stroke(true).add(x-size*.3f,y-2,1).add(x-size*.5f,y-8,1);out.ink.add(mark);}
  }
 }
 static JSONObject page(int style,int paper)throws Exception{
  currentStyle=style;Map<String,List<Ink.Stroke>> font=HandwritingStyles.make(style);PenScene s=new PenScene();
  text(s,font,"Ciao Davide!",95,125,42);text(s,font,"Hello, let's draw.",95,215,42);
  text(s,font,"Un foglio di idee.",95,305,42);
  PenScene cat=Sketches.make("cat");for(Ink.Stroke st:cat.ink)s.ink.add(Ink.transform(st,80,325,1.05f));
  text(s,font,"1 + 2 = 3",95,730,42);text(s,font,"Piccole idee, grandi sogni.",95,830,32);
  s.ink.addAll(PaperDesign.icons(1000,1350).ink);JSONArray ink=new JSONArray();for(Ink.Stroke st:s.ink)ink.put(st.json());JSONArray rules=new JSONArray();for(PaperDesign.Rule l:PaperDesign.rules(paper,1000,1350))rules.put(new JSONArray(new double[]{l.x1,l.y1,l.x2,l.y2,l.width,l.gray}));
  return new JSONObject().put("style",HandwritingStyles.NAMES[style]).put("paper",PaperDesign.NAMES[paper]).put("ink",ink).put("rules",rules);
 }
 public static void main(String[] args)throws Exception{
  JSONArray pages=new JSONArray();for(int paper=0;paper<4;paper++)for(int style=1;style<=3;style++)pages.put(page(style,paper));
  for(int style=1;style<=3;style++){Map<String,List<Ink.Stroke>> font=HandwritingStyles.make(style);for(char c='a';c<='z';c++)if(font.get(String.valueOf(c))==null||font.get(String.valueOf(c)).isEmpty())throw new AssertionError("Missing glyph");}
  if(PaperDesign.corner(990,1345,1000,1350)!=1||PaperDesign.corner(35,1310,1000,1350)!=2||PaperDesign.corner(200,1310,1000,1350)!=0)throw new AssertionError("Incorrect corner hit zones");
  try(PrintWriter out=new PrintWriter(args[0],"UTF-8")){out.println(pages.toString());}System.out.println("Preview geometry verified: 12 combinations, 3 monoline alphabets, 2 corner hit zones");
 }
}
