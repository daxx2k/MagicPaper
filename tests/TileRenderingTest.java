package com.davide.inkcompanion;
import java.util.*;
public class TileRenderingTest {
 static int checks=0;
 static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 static int flush(DirtyTiles plan,int[] source,int[][] tiles){int updated=0;for(int i=0;i<plan.count();i++)if(plan.dirty[i]){int w=plan.right(i)-plan.left(i),h=plan.bottom(i)-plan.top(i);if(tiles[i]==null)tiles[i]=new int[w*h];for(int y=0;y<h;y++)System.arraycopy(source,(plan.top(i)+y)*plan.width+plan.left(i),tiles[i],y*w,w);plan.dirty[i]=false;updated++;}return updated;}
 static int[] compose(DirtyTiles plan,int[][] tiles){int[] page=new int[plan.width*plan.height];for(int i=0;i<plan.count();i++){int w=plan.right(i)-plan.left(i),h=plan.bottom(i)-plan.top(i);for(int y=0;y<h;y++)System.arraycopy(tiles[i],y*w,page,(plan.top(i)+y)*plan.width+plan.left(i),w);}return page;}
 public static void main(String[] args){
  DirtyTiles plan=new DirtyTiles(517,773,256);check(plan.count()==12,"Partial edge tiles cover a non-divisible page");check(plan.dirtyPixels()==517L*773,"Initial texture upload covers each pixel exactly once");int[] source=new int[517*773];Random random=new Random(17);for(int i=0;i<source.length;i++)source[i]=random.nextInt();int[][] tiles=new int[plan.count()][];check(flush(plan,source,tiles)==12,"Initial frame initializes every tile");check(Arrays.equals(source,compose(plan,tiles)),"Initial tiled picture is pixel-identical");
  plan.mark(250,250,263,263);plan.mark(250,250,263,263);check(plan.dirtyPixels()==4L*256*256,"A boundary crossing updates four tiles once");check(flush(plan,source,tiles)==4,"Repeated input invalidations are deduplicated");plan.mark(-100,-100,-5,-5);check(plan.dirtyPixels()==0,"Fully off-screen invalidations ignored");
  for(int n=0;n<160;n++){int x=random.nextInt(580)-30,y=random.nextInt(830)-30,w=random.nextInt(50)+1,h=random.nextInt(50)+1,color=random.nextInt();for(int py=Math.max(0,y);py<Math.min(773,y+h);py++)for(int px=Math.max(0,x);px<Math.min(517,x+w);px++)source[py*517+px]=color;plan.mark(x,y,x+w,y+h);plan.mark(x,y,x+w,y+h);flush(plan,source,tiles);check(Arrays.equals(source,compose(plan,tiles)),"Incremental update exactly matches the canonical bitmap at step "+n);}
  DirtyTiles tablet=new DirtyTiles(1440,1920,256);Arrays.fill(tablet.dirty,false);tablet.mark(600,800,620,820);check(tablet.dirtyPixels()<1440L*1920/10,"Local pen motion changes substantially less bitmap data than a full page");check(tablet.count()==48,"Tablet-sized cache has bounded tile count");
  System.out.println("Tile rendering tests passed: "+checks+" checks for exact pixel reconstruction, clipped edges, dirty bounds and update deduplication");
 }
}
