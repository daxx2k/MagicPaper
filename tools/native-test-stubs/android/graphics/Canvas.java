package android.graphics;
public class Canvas {
 private final Bitmap bitmap;private Rect clip,saved;
 public Canvas(Bitmap b){bitmap=b;clip=new Rect(0,0,b.getWidth(),b.getHeight());}
 public int save(){saved=new Rect(clip);return 1;}
 public boolean clipRect(Rect r){return clip.intersect(r.left,r.top,r.right,r.bottom);}
 public void restoreToCount(int count){clip=saved;}
 public void drawBitmap(Bitmap source,float x,float y,Object paint){for(int py=clip.top;py<clip.bottom;py++)for(int px=clip.left;px<clip.right;px++)bitmap.setPixel(px,py,source.getPixel(px,py));}
}
