package android.graphics;
public class Bitmap {
 public enum Config {ARGB_8888}
 private final int w,h;private final int[] pixels;private boolean recycled;
 public Bitmap(){this(240,320);}public Bitmap(int w,int h){this.w=w;this.h=h;pixels=new int[w*h];}
 public boolean isRecycled(){return recycled;}public void recycle(){recycled=true;}
 public int getWidth(){return w;}public int getHeight(){return h;}
 public int getPixel(int x,int y){return pixels[y*w+x];}public void setPixel(int x,int y,int value){pixels[y*w+x]=value;}
 public void eraseColor(int color){java.util.Arrays.fill(pixels,color);}
 public Bitmap copy(Config c,boolean mutable){Bitmap result=new Bitmap(w,h);System.arraycopy(pixels,0,result.pixels,0,pixels.length);return result;}
}
