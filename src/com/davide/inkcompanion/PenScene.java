package com.davide.inkcompanion;
import java.util.*;

/** Resolution-independent scene used by the Android renderer and desktop previews. */
final class PenScene {
    static final class Label {final String text;final float x,y,width,size;Label(String t,float x,float y,float w,float s){text=t;this.x=x;this.y=y;width=w;size=s;}}
    final ArrayList<Ink.Stroke> ink=new ArrayList<>();
    final ArrayList<Label> labels=new ArrayList<>();
    void line(float... xy){Ink.Stroke s=new Ink.Stroke(true);s.width=2.3f;for(int i=0;i+1<xy.length;i+=2)s.add(xy[i],xy[i+1],1);if(s.points.size()>1)ink.add(s);}
    void ellipse(float cx,float cy,float rx,float ry){Ink.Stroke s=new Ink.Stroke(true);s.width=2.3f;for(int i=0;i<=80;i++){double a=2*Math.PI*i/80;s.add(cx+(float)Math.cos(a)*rx,cy+(float)Math.sin(a)*ry,1);}ink.add(s);}
    void bezier(float x0,float y0,float x1,float y1,float x2,float y2,float x3,float y3){Ink.Stroke s=new Ink.Stroke(true);s.width=2.3f;for(int i=0;i<=48;i++){float t=i/48f,u=1-t;s.add(u*u*u*x0+3*u*u*t*x1+3*u*t*t*x2+t*t*t*x3,u*u*u*y0+3*u*u*t*y1+3*u*t*t*y2+t*t*t*y3,1);}ink.add(s);}
    void box(float x,float y,float w,float h,float r){float k=.5522848f;line(x+r,y,x+w-r,y);bezier(x+w-r,y,x+w-r+k*r,y,x+w,y+r-k*r,x+w,y+r);line(x+w,y+r,x+w,y+h-r);bezier(x+w,y+h-r,x+w,y+h-r+k*r,x+w-r+k*r,y+h,x+w-r,y+h);line(x+w-r,y+h,x+r,y+h);bezier(x+r,y+h,x+r-k*r,y+h,x,y+h-r+k*r,x,y+h-r);line(x,y+h-r,x,y+r);bezier(x,y+r,x,y+r-k*r,x+r-k*r,y,x+r,y);}
    void arrow(float x1,float y1,float x2,float y2){line(x1,y1,x2,y2);double a=Math.atan2(y2-y1,x2-x1);float l=11;line(x2-(float)Math.cos(a-.45)*l,y2-(float)Math.sin(a-.45)*l,x2,y2,x2-(float)Math.cos(a+.45)*l,y2-(float)Math.sin(a+.45)*l);}
    void label(String text,float x,float y,float width,float size){if(text!=null&&!text.trim().isEmpty())labels.add(new Label(text,x,y,width,size));}
    PenScene scaled(float factor){PenScene out=new PenScene();for(Ink.Stroke s:ink){Ink.Stroke t=Ink.transform(s,0,0,factor);t.width=s.width;out.ink.add(t);}for(Label l:labels)out.label(l.text,l.x*factor,l.y*factor,l.width*factor,l.size*factor);return out;}
}
