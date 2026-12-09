package com.davide.inkcompanion;
import java.util.*;
/** Turn generated line art into real, erasable, animated pen strokes; no subject catalogue. */
final class RasterInk {
 static final int[] DX={0,1,1,1,0,-1,-1,-1},DY={-1,-1,0,1,1,1,0,-1};
 static final int MAX_PATHS=4096,MAX_POINTS=64000;
 static PenScene trace(int[] pixels,int width,int height){
  if(width<3||height<3||width>640||height>640||pixels.length!=width*height)throw new IllegalArgumentException("Invalid drawing image dimensions");
  int w=width+2,h=height+2;byte[] a=new byte[w*h];
  for(int y=0;y<height;y++)for(int x=0;x<width;x++){int c=pixels[y*width+x],alpha=c>>>24;int gray=(((c>>16)&255)*77+((c>>8)&255)*150+(c&255)*29)>>8;gray=(gray*alpha+255*(255-alpha))/255;if(gray<220)a[(y+1)*w+x+1]=1;}
  byte[] remove=new byte[a.length];
  for(int round=0;round<70;round++){boolean changed=false;for(int phase=0;phase<2;phase++){
   Arrays.fill(remove,(byte)0);for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int p=y*w+x;if(a[p]==0)continue;int n=a[p-w],ne=a[p-w+1],e=a[p+1],se=a[p+w+1],s=a[p+w],sw=a[p+w-1],west=a[p-1],nw=a[p-w-1],sum=n+ne+e+se+s+sw+west+nw;if(sum<2||sum>6)continue;
    int turns=(n==0&&ne==1?1:0)+(ne==0&&e==1?1:0)+(e==0&&se==1?1:0)+(se==0&&s==1?1:0)+(s==0&&sw==1?1:0)+(sw==0&&west==1?1:0)+(west==0&&nw==1?1:0)+(nw==0&&n==1?1:0);if(turns!=1)continue;
    boolean keep=phase==0?n*e*s!=0||e*s*west!=0:n*e*west!=0||n*s*west!=0;if(!keep)remove[p]=1;
   }for(int p=0;p<a.length;p++)if(remove[p]!=0){a[p]=0;changed=true;}
  }if(!changed)break;}
  byte[] used=new byte[a.length];ArrayList<ArrayList<float[]>> paths=new ArrayList<>();
  // Endpoints and junctions first, then closed contours. Diagonal shortcuts are excluded.
  for(int pass=0;pass<2;pass++)for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int start=y*w+x;if(a[start]==0)continue;int neighbors=degree(a,start,w);if(pass==0&&neighbors==2)continue;
   if(neighbors==0){
    if(pass==0){ArrayList<float[]> dot=new ArrayList<>();dot.add(new float[]{x-1,y-1});dot.add(new float[]{x-.75f,y-1});addPath(paths,dot);}
    continue;
   }
   for(int dir=0;dir<8;dir++){if(!edge(a,start,dir,w)||(used[start]&(1<<dir))!=0)continue;ArrayList<float[]> path=new ArrayList<>();path.add(new float[]{x-1,y-1});int cur=start,d=dir;
    for(int steps=0;steps<a.length;steps++){int next=cur+DY[d]*w+DX[d];used[cur]|=1<<d;used[next]|=1<<((d+4)%8);path.add(new float[]{next%w-1,next/w-1});cur=next;if(degree(a,cur,w)!=2)break;int nextDir=-1;for(int k=0;k<8;k++)if(edge(a,cur,k,w)&&(used[cur]&(1<<k))==0){nextDir=k;break;}if(nextDir<0)break;d=nextDir;}
    if(path.size()>=2)addPath(paths,path);
   }
  }
  // Preserve every contour. Reduce points only within a subpixel geometric error bound.
  int count=0;PenScene out=new PenScene();
  for(ArrayList<float[]> path:paths){
   ArrayList<float[]> simplified=simplify(path,.5f);count+=simplified.size();
   if(count>MAX_POINTS)throw new IllegalArgumentException("Drawing contains too many points");
   Ink.Stroke stroke=new Ink.Stroke(true);stroke.width=2.6f;stroke.pencil=true;
   for(float[] p:simplified)stroke.add(p[0]*900/width,p[1]*900/width,1);
   out.ink.add(stroke);
  }
  out.ink.sort((b,c)->{float[] bb=Ink.bounds(Collections.singletonList(b)),cb=Ink.bounds(Collections.singletonList(c));int band=Integer.compare((int)Math.floor(bb[1]/40),(int)Math.floor(cb[1]/40));return band!=0?band:Float.compare(bb[0],cb[0]);});
  if(out.ink.isEmpty())throw new IllegalArgumentException("The generated image had no readable pen lines");return out;
 }
 static void addPath(ArrayList<ArrayList<float[]>> paths,ArrayList<float[]> path){
  if(paths.size()>=MAX_PATHS)throw new IllegalArgumentException("Drawing contains too many contours");
  paths.add(path);
 }
 static ArrayList<float[]> simplify(ArrayList<float[]> path,float tolerance){
  // Very large contours are retained verbatim instead of risking quadratic simplification.
  if(path.size()<3||path.size()>8192)return path;
  boolean[] keep=new boolean[path.size()];keep[0]=keep[keep.length-1]=true;
  ArrayDeque<int[]> pending=new ArrayDeque<>();pending.push(new int[]{0,path.size()-1});
  while(!pending.isEmpty()){
   int[] range=pending.pop();int first=range[0],last=range[1],split=-1;
   float[] a=path.get(first),b=path.get(last);float dx=b[0]-a[0],dy=b[1]-a[1],length=dx*dx+dy*dy,max=tolerance*tolerance;
   for(int i=first+1;i<last;i++){
    float[] p=path.get(i);float t=length==0?0:Math.max(0,Math.min(1,((p[0]-a[0])*dx+(p[1]-a[1])*dy)/length));
    float ex=p[0]-a[0]-t*dx,ey=p[1]-a[1]-t*dy,distance=ex*ex+ey*ey;
    if(distance>max){max=distance;split=i;}
   }
   if(split>=0){keep[split]=true;pending.push(new int[]{first,split});pending.push(new int[]{split,last});}
  }
  ArrayList<float[]> out=new ArrayList<>();for(int i=0;i<path.size();i++)if(keep[i])out.add(path.get(i));return out;
 }
 static boolean edge(byte[] a,int p,int d,int w){int q=p+DY[d]*w+DX[d];if(q<0||q>=a.length||a[q]==0)return false;if(DX[d]!=0&&DY[d]!=0&&(a[p+DX[d]]!=0||a[p+DY[d]*w]!=0))return false;return true;}
 static int degree(byte[] a,int p,int w){int count=0;for(int d=0;d<8;d++)if(edge(a,p,d,w))count++;return count;}
}
