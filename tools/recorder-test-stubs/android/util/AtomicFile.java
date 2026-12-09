package android.util;
import java.io.*;import java.nio.file.*;
public class AtomicFile {
 private final File base;private final File pending;
 public AtomicFile(File base){this.base=base;this.pending=new File(base.getPath()+".new");}
 public FileInputStream openRead()throws IOException{return new FileInputStream(base);}
 public FileOutputStream startWrite()throws IOException{return new FileOutputStream(pending);}
 public void finishWrite(FileOutputStream out)throws IOException{out.close();Files.move(pending.toPath(),base.toPath(),StandardCopyOption.REPLACE_EXISTING);}
 public void failWrite(FileOutputStream out){try{out.close();Files.deleteIfExists(pending.toPath());}catch(IOException ignored){}}
}
