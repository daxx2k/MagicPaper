package com.davide.inkcompanion;
/** Deterministic graphite filaments over an editable vector centreline. */
final class PencilBrush {
 interface Sink {void line(float ax,float ay,float bx,float by,float width,int alpha);}
 static float grain(float x,float y,int seed){int h=(Math.round(x*2)*73856093)^(Math.round(y*2)*19349663)^(seed*83492791);h^=h>>>13;h*=1274126177;return (h&65535)/65535f;}
 static void draw(Ink.Stroke s,Sink out){
  for(int i=1;i<s.points.size();i++){float[] a=s.points.get(i-1),b=s.points.get(i);float dx=b[0]-a[0],dy=b[1]-a[1],length=(float)Math.hypot(dx,dy),nx=length==0?0:-dy/length,ny=length==0?1:dx/length;
   float pressure=Math.max(.35f,Math.min(1.5f,b[2])),noise=grain((a[0]+b[0])/2,(a[1]+b[1])/2,3),base=s.width*(.78f+.22f*pressure);
   out.line(a[0],a[1],b[0],b[1],base*(.52f+noise*.15f),155+(int)(noise*58));
   for(int pass=0;pass<2;pass++){float side=pass==0?-1:1,oa=side*base*(.23f+.1f*grain(a[0],a[1],pass+9)),ob=side*base*(.23f+.1f*grain(b[0],b[1],pass+9));out.line(a[0]+nx*oa,a[1]+ny*oa,b[0]+nx*ob,b[1]+ny*ob,base*.22f,55+(int)(noise*65));}
  }
 }
}
