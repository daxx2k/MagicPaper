package com.davide.inkcompanion;
import java.util.*;
/** Shared page geometry for the preview and the upcoming Android UI. */
final class PaperDesign {
 static final String[] NAMES={"Blank","Ruled","Squared","Graph paper"};
 static final class Rule {final float x1,y1,x2,y2,width;final int gray;Rule(float a,float b,float c,float d,float w,int g){x1=a;y1=b;x2=c;y2=d;width=w;gray=g;}}
 static List<Rule> rules(int kind,float width,float height){ArrayList<Rule> out=new ArrayList<>();if(kind==0)return out;
  float step=kind==3?10:40;for(float y=40;y<height;y+=step){boolean major=kind!=3||Math.round((y-40)/step)%5==0;out.add(new Rule(0,y,width,y,major?.8f:.5f,major?225:244));}
  if(kind>=2)for(float x=40;x<width;x+=step){boolean major=kind!=3||Math.round((x-40)/step)%5==0;out.add(new Rule(x,0,x,height,major?.8f:.5f,major?225:244));}
  if(kind==1)out.add(new Rule(64,0,64,height,.9f,218));return out;
 }
 static int corner(float x,float y,float width,float height){if(y<height-80)return 0;if(x>width-82)return 1;if(x<82)return 2;return 0;}
 static PenScene icons(float width,float height){PenScene s=new PenScene();float y=height-66;
  // A lightly sketched sheet: small overrun, uneven curves and a faint second pass.
  s.bezier(27,y+1,35,y-.5f,47,y+1,55,y);
  s.bezier(26.8f,y-.8f,26,y+12,27.5f,y+30,26.5f,y+41);
  s.bezier(25.5f,y+40.5f,39,y+39.5f,54,y+42,65.5f,y+40);
  s.bezier(65,y+41,64,y+30,65.8f,y+17,64.8f,y+10);
  s.bezier(54.8f,y,58,y+3,61.2f,y+7,65,y+10.5f);
  s.bezier(55,y-.3f,54,y+3.5f,55.2f,y+7,54.8f,y+10.2f);
  s.bezier(54.8f,y+10.2f,58,y+9.5f,61.7f,y+10.8f,65,y+10);
  s.bezier(37,y+23.4f,42,y+22.7f,49,y+23.8f,55.8f,y+23);
  s.bezier(46.4f,y+13.8f,45.6f,y+20,46.8f,y+26,46,y+32.5f);
  for(Ink.Stroke st:s.ink)st.width=1.25f;
  s.bezier(25.3f,y+8,25.7f,y+19,25.3f,y+31,25.7f,y+37);
  s.bezier(30,y+42,39,y+41.3f,52,y+42.8f,60,y+41.8f);
  s.ink.get(s.ink.size()-1).width=.48f;s.ink.get(s.ink.size()-2).width=.48f;
  // A lightly sketched turned-up corner, using the same pencil as the new-page sheet.
  int fold=s.ink.size();
  s.bezier(width-64,height-.5f,width-63,height-20,width-65.1f,height-44,width-63.8f,height-65);
  s.bezier(width-65,height-63.7f,width-45,height-64.8f,width-21,height-63.1f,width-.5f,height-64);
  s.bezier(width-64,height-.5f,width-60,height-37,width-40,height-60,width-1,height-64);
  for(int i=fold;i<s.ink.size();i++)s.ink.get(i).width=1.25f;
  s.bezier(width-66,height-6,width-63,height-31,width-44,height-57,width-12,height-62);
  s.bezier(width-66,height-16,width-66.8f,height-34,width-65.5f,height-48,width-66,height-57);
  s.bezier(width-58,height-66,width-42,height-66.4f,width-26,height-65.7f,width-14,height-66);
  for(int i=fold+3;i<s.ink.size();i++)s.ink.get(i).width=.48f;
  return s;
 }
}
