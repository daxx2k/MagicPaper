package com.davide.inkcompanion;

/** Temporary indicator geometry; never becomes part of a saved page. */
public final class NotebookThinkingDots {
    private NotebookThinkingDots(){}
    public static int[] bounds(int width,int height,float inkBottom){
        if(width<1||height<1)return null;
        float scale=width/1000f;
        int w=Math.min(width,Math.max(1,(int)Math.ceil(76*scale)));
        int h=Math.min(height,Math.max(1,(int)Math.ceil(28*scale)));
        int left=(int)(36*scale),top=(int)Math.ceil(inkBottom+14*scale);
        left=Math.max(0,Math.min(width-w,left));top=Math.max(0,Math.min(height-h,top));
        return new int[]{left,top,left+w,top+h};
    }
}
