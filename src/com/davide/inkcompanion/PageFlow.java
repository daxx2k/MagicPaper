package com.davide.inkcompanion;

/** Compact placement in virtual pages; animation turns pages at exact boundaries. */
final class PageFlow {
    final float pageHeight,top=34,bottom=38,gap=16;
    float cursor;
    static final class Slot {final float y,scale;Slot(float y,float s){this.y=y;this.scale=s;}}
    PageFlow(float pageHeight,float used){this.pageHeight=Math.max(300,pageHeight);cursor=Math.max(top,used);}
    Slot place(float height,boolean picture){
        height=Math.max(1,height);float base=(float)Math.floor(cursor/pageHeight)*pageHeight;
        float available=base+pageHeight-bottom-cursor,scale=Math.min(1,(pageHeight-top-bottom)/height);
        if(height*scale>available){
            if(picture&&available>=height*.78f&&available>130)scale=Math.min(scale,available/height);
            else {base+=pageHeight;cursor=base+top;scale=Math.min(1,(pageHeight-top-bottom)/height);}
        }
        Slot slot=new Slot(cursor,scale);cursor+=height*scale+gap;return slot;
    }
}
