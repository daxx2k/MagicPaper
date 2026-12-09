package com.davide.inkcompanion;
import java.util.*;
/** Pixel-exact coverage and deduplicated changes for a tiled ink bitmap. */
final class DirtyTiles {
 final int width,height,size,cols,rows;final boolean[] dirty;
 DirtyTiles(int width,int height,int size){if(width<1||height<1||size<1)throw new IllegalArgumentException("Invalid tile dimensions");this.width=width;this.height=height;this.size=size;cols=(width+size-1)/size;rows=(height+size-1)/size;dirty=new boolean[cols*rows];all();}
 int count(){return dirty.length;}int left(int i){return (i%cols)*size;}int top(int i){return (i/cols)*size;}int right(int i){return Math.min(width,left(i)+size);}int bottom(int i){return Math.min(height,top(i)+size);}
 void all(){Arrays.fill(dirty,true);}
 void mark(int left,int top,int right,int bottom){left=Math.max(0,left);top=Math.max(0,top);right=Math.min(width,right);bottom=Math.min(height,bottom);if(left>=right||top>=bottom)return;for(int y=top/size;y<=(bottom-1)/size;y++)for(int x=left/size;x<=(right-1)/size;x++)dirty[y*cols+x]=true;}
 long dirtyPixels(){long total=0;for(int i=0;i<dirty.length;i++)if(dirty[i])total+=(long)(right(i)-left(i))*(bottom(i)-top(i));return total;}
}
