package com.davide.inkcompanion;
import java.util.*;
public class AppearanceTest {
 static int checks=0;
 static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 public static void main(String[] args){
  for(int style=1;style<=3;style++){Map<String,List<Ink.Stroke>> font=HandwritingStyles.make(style);
   for(char c: "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.,!?:;+-=()/'\"%".toCharArray()){
    List<Ink.Stroke> glyph=font.get(String.valueOf(c));check(glyph!=null&&!glyph.isEmpty(),"Missing drawable glyph "+style+" "+c);
    float[] bounds=Ink.bounds(glyph);check(Float.isFinite(bounds[0]+bounds[1]+bounds[2]+bounds[3]),"Finite font geometry");float advance=Ink.glyphAdvance(glyph,40*1.35f,40);check(advance>(bounds[2]-bounds[0])*40*1.35f,"Positive measured glyph gap");
   }
  }
  check(PaperDesign.rules(0,1000,1350).isEmpty(),"Blank paper has no rules");
  for(int style=1;style<=3;style++)for(PaperDesign.Rule rule:PaperDesign.rules(style,1000,1350)){check(rule.y1<=1350&&rule.y2<=1350,"Paper rules remain within the full sheet");check(rule.gray>=210&&rule.gray<=250,"Paper pattern remains lighter than ink");}
  for(int style=1;style<=3;style++){boolean bottom=false;for(PaperDesign.Rule rule:PaperDesign.rules(style,1000,1350))if(rule.y1>=1270||rule.y2==1350)bottom=true;check(bottom,"Paper pattern continues behind lower-corner controls");}
  check(PaperDesign.rules(3,1000,1350).size()>PaperDesign.rules(2,1000,1350).size()*3,"Millimetre paper has finer subdivisions");
  for(Ink.Stroke stroke:PaperDesign.icons(1000,1350).ink){float[] b=Ink.bounds(Collections.singletonList(stroke));check(b[0]>=0&&b[2]<=1000&&b[1]>=1270&&b[3]<=1350,"Icons confined to footer");check(stroke.width<=1.25f,"Light pencil icon strokes");}
  check(PaperDesign.corner(5,1340,1000,1350)==2,"New page target");check(PaperDesign.corner(995,1340,1000,1350)==1,"Settings target");check(PaperDesign.corner(500,1340,1000,1350)==0,"Footer middle does not activate a control");check(PaperDesign.corner(990,1000,1000,1350)==0,"Body writing does not activate a corner");
  System.out.println("Appearance tests passed: "+checks+" checks for font coverage/spacing, paper contrast, footer geometry and touch targets");
 }
}
