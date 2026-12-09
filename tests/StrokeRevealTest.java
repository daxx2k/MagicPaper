package com.davide.inkcompanion;

import java.util.*;

public class StrokeRevealTest {
    private static int checks;
    private static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    private static float length(List<Ink.Stroke> paths){
        float total=0;
        for(Ink.Stroke path:paths)for(int i=1;i<path.points.size();i++){
            float[] a=path.points.get(i-1),b=path.points.get(i);
            total+=(float)Math.hypot(b[0]-a[0],b[1]-a[1]);
        }
        return total;
    }
    public static void main(String[] args){
        Ink.Stroke contour=new Ink.Stroke(true).add(0,0,.4f).add(100,0,1).add(100,100,1);
        contour.pencil=true;contour.width=2.6f;
        StrokeReveal reveal=new StrokeReveal(Collections.singletonList(contour));
        List<Ink.Stroke> first=reveal.next(25);
        check(!reveal.done(),"Long contour cannot appear in one frame");
        check(Math.abs(length(first)-25)<.001f,"Frame distance is bounded");
        float[] tip=first.get(0).points.get(1);
        check(tip[0]==25&&tip[1]==0&&Math.abs(tip[2]-.55f)<.001f,"Tip and pressure interpolate along the segment");
        check(first.get(0).pencil&&first.get(0).width==2.6f,"Pencil metadata survives each piece");
        float sum=length(first);int frames=1;
        while(!reveal.done()){
            List<Ink.Stroke> next=reveal.next(25);
            check(length(next)<=25.001f,"No later frame draws a full contour at once");
            sum+=length(next);frames++;
        }
        check(frames==8&&Math.abs(sum-200)<.001f,"All geometry appears over successive frames without omissions");
        check(reveal.next(25).isEmpty(),"Finished animation never duplicates ink");
        check(contour.points.size()==3&&contour.points.get(1)[0]==100,"Source geometry remains unchanged");

        Ink.Stroke separate=new Ink.Stroke(true).add(500,500,1).add(510,500,1);
        reveal=new StrokeReveal(Arrays.asList(contour,separate));
        List<Ink.Stroke> all=reveal.next(1000);
        check(all.size()==2&&Math.abs(length(all)-210)<.001f,"Pen lifts do not create connecting lines");
        check(all.get(1).points.get(0)[0]==500,"New contour begins at its own start");
        reveal=new StrokeReveal(Arrays.asList(contour,separate));
        float firstLength=length(reveal.nextPenFrame(1000));
        check(firstLength>0&&firstLength<200,"Even a large frame budget traces only part of a stroke");
        List<Ink.Stroke> endOfFirst=reveal.nextPenFrame(1000);
        check(endOfFirst.size()==1&&Math.abs(firstLength+length(endOfFirst)-200)<.001f,
            "The frame ends at the pen lift even with distance left");
        check(reveal.nextPenFrame(1000).get(0).points.get(0)[0]==500,"The next frame starts at the next stroke");

        Ink.Stroke zeros=new Ink.Stroke(true).add(1,1,1).add(1,1,1).add(1,1,1);
        reveal=new StrokeReveal(Arrays.asList(new Ink.Stroke(true),zeros,separate));
        reveal.next(100);
        check(reveal.done(),"Empty paths and repeated points cannot stall the animation");
        check(new StrokeReveal(Collections.emptyList()).done(),"Empty drawing completes immediately");
        boolean rejected=false;
        try{new StrokeReveal(Collections.singletonList(contour)).next(Float.NaN);}catch(IllegalArgumentException expected){rejected=true;}
        check(rejected,"Invalid timing budget is rejected");
        Ink.Stroke dot=new Ink.Stroke(true).add(3,4,1);
        reveal=new StrokeReveal(Collections.singletonList(dot));
        List<Ink.Stroke> punctuation=reveal.next(10);
        check(reveal.done()&&punctuation.size()==1&&punctuation.get(0).points.size()==2,"Single-point punctuation remains visible in text animation");
        check(StrokeReveal.length(Collections.singletonList(contour))==200,"Text pacing uses actual contour length");
        check(StrokeReveal.length(Collections.singletonList(dot))>0,"Punctuation has a nonzero animation budget");
        for(int style=0;style<4;style++){
            List<Ink.Stroke> text=NotebookLettering.layout("Ciao Davide! Come stai?",1000,1000,40,style,36);
            check(text!=null&&!text.isEmpty(),"Handwriting style produces text paths");
            reveal=new StrokeReveal(text);float drawn=0;int ticks=0;
            while(!reveal.done()&&ticks++<1000)drawn+=length(reveal.next(40));
            check(reveal.done()&&ticks>1&&Math.abs(drawn-length(text))<.1f,"Progressive text preserves complete glyph geometry in every style");
        }
        System.out.println("Stroke reveal checks passed: "+checks);
    }
}
