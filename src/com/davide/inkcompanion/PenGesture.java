package com.davide.inkcompanion;
import java.util.*;

final class PenGesture {
    enum Kind {NONE,SCRATCH,CIRCLE}
    static Kind detect(Ink.Stroke gesture,List<Ink.Stroke> underlying){
        if(gesture.points.size()<10)return Kind.NONE;
        float[] b=Ink.bounds(Collections.singletonList(gesture));float w=b[2]-b[0],h=b[3]-b[1];
        if(w<60||h<5)return Kind.NONE;
        int contained=0;for(Ink.Stroke s:underlying){if(s==gesture)continue;for(float[] p:s.points)if(p[0]>b[0]+3&&p[0]<b[2]-3&&p[1]>b[1]+3&&p[1]<b[3]-3){contained++;break;}}
        if(contained==0)return Kind.NONE;
        float length=0;int reversals=0,lastSign=0;float anchor=gesture.points.get(0)[0];
        for(int i=1;i<gesture.points.size();i++){
            float[] a=gesture.points.get(i-1),p=gesture.points.get(i);length+=Math.hypot(p[0]-a[0],p[1]-a[1]);
            float d=p[0]-anchor;if(Math.abs(d)>w*.18f){int sign=d>0?1:-1;if(lastSign!=0&&sign!=lastSign)reversals++;lastSign=sign;anchor=p[0];}
        }
        if(w>h*1.7f&&h<85&&reversals>=3&&length>w*3)return Kind.SCRATCH;
        float[] a=gesture.points.get(0),z=gesture.points.get(gesture.points.size()-1);
        if(h>=30&&w/h>.35f&&w/h<5&&contained>=2&&Math.hypot(z[0]-a[0],z[1]-a[1])<Math.min(w,h)*.28f){
            float cx=(b[0]+b[2])/2,cy=(b[1]+b[3])/2,total=0,last=(float)Math.atan2(a[1]-cy,a[0]-cx);
            for(float[] p:gesture.points){float angle=(float)Math.atan2(p[1]-cy,p[0]-cx),d=angle-last;while(d>Math.PI)d-=2*Math.PI;while(d<-Math.PI)d+=2*Math.PI;total+=d;last=angle;}
            if(Math.abs(total)>5.1&&length>2.2f*(w+h)/2)return Kind.CIRCLE;
        }
        return Kind.NONE;
    }
}
