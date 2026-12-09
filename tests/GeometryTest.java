import com.davide.inkcompanion.Ink;
import java.util.*;

public class GeometryTest {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args) throws Exception {
        Map<String,List<Ink.Stroke>> alphabet=Ink.alphabet();
        for(char ch: "abcdefghijklmnopqrstuvwxyz0123456789.,!?:;+-=()/\"'%".toCharArray()){
            check(alphabet.containsKey(""+ch),"Missing glyph: "+ch);
            for(Ink.Stroke s:alphabet.get(""+ch))check(s.points.size()>=2,"Undrawable glyph "+ch);
        }
        Ink.Stroke source=new Ink.Stroke(false).add(10,20,.4f).add(110,70,.9f);
        source.add(Float.NaN,2,1).add(2,Float.POSITIVE_INFINITY,1);
        check(source.points.size()==2,"Nonfinite coordinates rejected");
        List<Ink.Stroke> normalized=Ink.normalize(Arrays.asList(source));
        check(normalized.get(0).points.get(0)[0]==0,"Glyph origin X");
        check(normalized.get(0).points.get(0)[1]==0,"Glyph origin Y");
        check(normalized.get(0).points.get(1)[0]==1,"Aspect ratio normalization X");
        check(normalized.get(0).points.get(1)[1]==.5f,"Aspect ratio normalization Y");
        Ink.Stroke positioned=Ink.transform(normalized.get(0),200,300,40);
        check(positioned.ai,"Generated paths flagged as AI");
        check(positioned.points.get(1)[0]==240&&positioned.bottom()==320,"Glyph placement");
        check(positioned.points.get(0)[2]==.4f,"Pressure retained");
        check(Ink.normalize(Collections.emptyList()).isEmpty(),"Empty calibration safe");
        Ink.Stroke sparse=new Ink.Stroke(true).add(0,0,1).add(100,0,1);
        Ink.Stroke dense=new Ink.Stroke(true);for(int i=0;i<=100;i++)dense.add(i,0,1);
        check(Ink.resample(sparse,2).points.size()==Ink.resample(dense,2).points.size(),"Animation independent of sampling density");
        check(Ink.resample(sparse,2).points.get(50)[0]==100,"Resampling retains endpoint");
        Ink.Stroke dot=new Ink.Stroke(false).add(5,5,1);
        check(Float.isFinite(Ink.normalize(Arrays.asList(dot)).get(0).points.get(0)[0]),"Dot calibration finite");
        java.nio.file.Path pages=java.nio.file.Files.createTempDirectory("magic-pencil-pages");
        java.nio.file.Files.write(pages.resolve("page-2.json"),new byte[]{1});
        java.nio.file.Files.write(pages.resolve("page-3.json"),new byte[]{2});
        check(Ink.unusedPage(pages.toFile(),1,1)==4,"Automatic page turn must not overwrite archived pages");
        check(Ink.unusedPage(pages.toFile(),1,7)==8,"Automatic page turn respects last page");
        // The actual drawn bounds, not a fixed character count, determine spacing.
        for(String a:alphabet.keySet())for(String b:alphabet.keySet()){
            float size=36,scale=size*1.35f;float[] ba=Ink.bounds(alphabet.get(a)),bb=Ink.bounds(alphabet.get(b));
            float endA=(ba[2]-ba[0])*scale;
            float startB=Ink.glyphAdvance(alphabet.get(a),scale,size);
            check(startB-endA>=size*.19f,"Overlapping glyph pair "+a+b);
        }
        check(!Ink.needsShapedText("Perché c’è già una risposta? Hello!"),"Italian accents must keep the pen font");
        check(!Ink.needsShapedText("Hello — use π or → here 😊"),"Symbols must not switch the paragraph font");
        check(Ink.needsShapedText("مرحبا بالعالم"),"Arabic retains shaped rendering");
        ArrayList<Ink.Stroke> erased=new ArrayList<>();
        Ink.Stroke line=new Ink.Stroke(false).add(0,50,.5f).add(100,50,1);
        Ink.Stroke untouched=new Ink.Stroke(true).add(0,200,1).add(100,200,1);
        erased.add(line);erased.add(untouched);
        check(Ink.erase(erased,50,0,50,100,10),"Swept back eraser must hit long segments between stored points");
        check(erased.size()==3,"Erase splits a line into two surviving fragments");
        check(erased.get(2)==untouched,"Unrelated AI ink stays untouched");
        check(erased.get(0).points.get(0)[0]==0,"Left remainder retained");
        check(erased.get(1).points.get(erased.get(1).points.size()-1)[0]==100,"Right remainder retained");
        for(int i=0;i<2;i++)for(float[] point:erased.get(i).points)check(Math.abs(point[0]-50)>9.9f,"Erased ink must not remain in saved paths");
        int count=erased.size();check(!Ink.erase(erased,400,400,450,450,10)&&erased.size()==count,"Erasing blank space changes nothing");
        check(Ink.erase(erased,-10,200,110,200,10),"Eraser also removes AI strokes");
        check(erased.size()==2,"AI stroke removed without affecting user fragments");
        System.out.println("PASS: glyph-pair spacing, Latin/Unicode font stability, swept eraser, archived pages, pressure and stroke geometry");
    }
}
