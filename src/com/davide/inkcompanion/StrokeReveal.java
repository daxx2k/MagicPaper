package com.davide.inkcompanion;

import java.util.ArrayList;
import java.util.List;

/** Advances along pen paths by distance, preserving pen lifts between contours. */
public final class StrokeReveal {
    private final List<Ink.Stroke> paths;
    private int pathIndex,pointIndex;
    private float x,y,pressure,pathLength;

    public StrokeReveal(List<Ink.Stroke> paths) {
        this.paths=paths;
        beginPath();
    }

    private void beginPath() {
        while(pathIndex<paths.size()&&paths.get(pathIndex).points.isEmpty())pathIndex++;
        if(done())return;
        float[] start=paths.get(pathIndex).points.get(0);
        x=start[0];y=start[1];pressure=start[2];pointIndex=1;
        pathLength=0;
        List<float[]> points=paths.get(pathIndex).points;
        for(int i=1;i<points.size();i++){
            float[] a=points.get(i-1),b=points.get(i);
            pathLength+=(float)Math.hypot(b[0]-a[0],b[1]-a[1]);
        }
    }

    public boolean done() {return pathIndex>=paths.size();}

    public static float length(List<Ink.Stroke> paths) {
        float total=0;
        for(Ink.Stroke path:paths){
            if(path.points.size()==1)total+=1;
            for(int i=1;i<path.points.size();i++){
                float[] a=path.points.get(i-1),b=path.points.get(i);
                total+=(float)Math.hypot(b[0]-a[0],b[1]-a[1]);
            }
        }
        return total;
    }

    public List<Ink.Stroke> next(float distance) {
        return advance(distance,false);
    }

    /** Show at least two frames of each visible pen stroke, with a lift between paths. */
    public List<Ink.Stroke> nextPenFrame(float distance) {
        if(!done()&&pathLength>1)distance=Math.min(distance,pathLength*.55f);
        return advance(distance,true);
    }

    private List<Ink.Stroke> advance(float distance,boolean stopAtLift) {
        if(!Float.isFinite(distance)||distance<=0)throw new IllegalArgumentException("Positive reveal distance required");
        ArrayList<Ink.Stroke> result=new ArrayList<>();
        while(distance>0&&!done()) {
            Ink.Stroke source=paths.get(pathIndex);
            Ink.Stroke piece=new Ink.Stroke(true);
            piece.width=source.width;piece.pencil=source.pencil;piece.annotation=source.annotation;
            piece.add(x,y,pressure);
            if(source.points.size()==1){piece.add(x,y,pressure);distance=Math.max(0,distance-1);}
            while(distance>0&&pointIndex<source.points.size()) {
                float[] target=source.points.get(pointIndex);
                float length=(float)Math.hypot(target[0]-x,target[1]-y);
                if(length<=distance) {
                    x=target[0];y=target[1];pressure=target[2];
                    pointIndex++;distance-=length;
                }else{
                    float fraction=distance/length;
                    x+=(target[0]-x)*fraction;y+=(target[1]-y)*fraction;
                    pressure+=(target[2]-pressure)*fraction;distance=0;
                }
                piece.add(x,y,pressure);
            }
            if(piece.points.size()>1)result.add(piece);
            if(pointIndex>=source.points.size()){pathIndex++;beginPath();if(stopAtLift)break;}
        }
        return result;
    }
}
