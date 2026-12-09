package com.davide.inkcompanion;
import android.graphics.*;
import java.util.*;
/** Only changed small textures are rewritten; the canonical page bitmap remains intact. */
final class BitmapTiles {
 static final int SIZE=256;
 private static final class Tile {final Bitmap image;final Canvas canvas;Tile(int w,int h){image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);canvas=new Canvas(image);}}
 final ArrayList<Tile> tiles=new ArrayList<>();DirtyTiles plan;boolean failed;int width,height,lastUpdated,lastChanged;long lastPixels;
 boolean ensure(int w,int h){if(w==width&&h==height){if(failed)return false;if(plan!=null)return true;}release();width=w;height=h;try{plan=new DirtyTiles(w,h,SIZE);for(int i=0;i<plan.count();i++)tiles.add(new Tile(plan.right(i)-plan.left(i),plan.bottom(i)-plan.top(i)));return true;}catch(OutOfMemoryError e){release();width=w;height=h;failed=true;return false;}}
 void invalidateAll(){if(plan!=null)plan.all();}
 void invalidate(Rect r){if(plan!=null&&r!=null)plan.mark(r.left,r.top,r.right,r.bottom);}
 void draw(Canvas display,Bitmap source){
  lastUpdated=0;lastPixels=plan.dirtyPixels();
  for(int i=0;i<tiles.size();i++){Tile tile=tiles.get(i);if(plan.dirty[i]){tile.canvas.drawBitmap(source,-plan.left(i),-plan.top(i),null);plan.dirty[i]=false;lastUpdated++;}display.drawBitmap(tile.image,plan.left(i),plan.top(i),null);}if(lastUpdated>0)lastChanged=lastUpdated;
 }
 String summary(){return failed?"Ink cache: standard (memory fallback)":plan==null?"Ink cache: standard":"Ink cache: last change "+lastChanged+" / "+plan.count()+" tiles";}
 void release(){for(Tile t:tiles)t.image.recycle();tiles.clear();plan=null;failed=false;width=height=lastUpdated=lastChanged=0;lastPixels=0;}
}
