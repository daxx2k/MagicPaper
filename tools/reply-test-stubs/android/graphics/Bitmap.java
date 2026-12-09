package android.graphics;
public class Bitmap {
 public enum CompressFormat {PNG}
 public boolean recycled;
 public boolean compress(CompressFormat format,int quality,java.io.OutputStream out){try{out.write(1);return true;}catch(java.io.IOException e){return false;}}
 public void recycle(){recycled=true;}
 public int getWidth(){return 160;}
 public int getHeight(){return 160;}
 public void getPixels(int[] out,int offset,int stride,int x,int y,int width,int height){
  java.util.Arrays.fill(out,0xffffffff);
  for(int row=30;row<=130;row++)for(int col=30;col<=130;col++)
   if(row<33||row>127||col<33||col>127)out[row*160+col]=0xff111111;
 }
}
