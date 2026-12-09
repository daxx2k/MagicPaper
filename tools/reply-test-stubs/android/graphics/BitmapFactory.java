package android.graphics;
public class BitmapFactory {
 public static class Options {public boolean inJustDecodeBounds;public int outWidth,outHeight,inSampleSize;}
 public static Bitmap decodeByteArray(byte[] bytes,int offset,int length,Options options){
  options.outWidth=160;options.outHeight=160;return options.inJustDecodeBounds?null:new Bitmap();
 }
}
