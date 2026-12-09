package com.davide.inkcompanion;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.json.JSONObject;

public class NotebookDrawingTest {
    private static int checks;
    private static void check(boolean condition,String message) {
        checks++;if(!condition)throw new AssertionError(message);
    }
    private static JSONObject answer(String user,String reply) throws Exception {
        return new JSONObject().put("user",user).put("reply",reply);
    }
    public static void main(String[] args) throws Exception {
        NotebookDrawing.Plan greeting=NotebookDrawing.plan(answer("ciao","Ciao Davide!"));
        check(!greeting.draws()&&greeting.text.equals("Ciao Davide!"),"Conversation stays text-only");
        NotebookDrawing.Plan zombie=NotebookDrawing.plan(answer("disegna uno zombie","Metto uno zombie per te"));
        check(zombie.draws()&&zombie.text.isEmpty(),"Explicit requests produce artwork without a promise");
        check(zombie.memoryReply().contains("zombie"),"Drawing subject remains available to follow-ups");
        NotebookDrawing.Plan imaginary=NotebookDrawing.plan(answer("描いてください","")
                .put("image_prompt","A tiny astronaut walking a giraffe on Saturn"));
        check(imaginary.draws(),"Model routes languages outside the local keyword list");
        JSONObject payload=NotebookDrawing.payload(imaginary,"configured-image-model");
        check(payload.getString("model").equals("configured-image-model"),"Existing image model preference retained");
        check(payload.getString("prompt").contains("giraffe on Saturn"),"Arbitrary scene survives routing");
        check(payload.getString("output_format").equals("png")&&payload.getInt("n")==1,"One image requested");
        check(!NotebookDrawing.plan(answer("non disegnarmi uno zombie","Va bene")
                .put("image_prompt","zombie")).draws(),"Negative request overrides a spurious prompt");
        check(!NotebookDrawing.plan(answer("disegna quello","Che cosa?")
                .put("needs_clarification",true).put("image_prompt","unknown")).draws(),"Clarification never generates speculative artwork");
        check(NotebookDrawing.plan(answer("draw and explain a cell","The nucleus stores DNA.")
                .put("include_explanation",true)).text.contains("nucleus"),"Requested explanation survives");

        Ink.Stroke source=new Ink.Stroke(true).add(100,200,1).add(900,200,1).add(900,800,1);
        List<Ink.Stroke> input=Arrays.asList(source);
        List<Ink.Stroke> normal=NotebookDrawing.place(input,350,1000,1050,"normal");
        float[] n=Ink.bounds(normal);
        check(n[1]>=350&&n[3]<=1050,"Drawing follows writing and fits the page");
        check(n[2]-n[0]<=420.01f&&n[3]-n[1]<=260.01f,"Default artwork stays compact");
        check(Math.abs((n[0]+n[2])/2-500)<.01f,"Actual ink is centered without image margins");
        check(normal.get(0).pencil,"Pencil brush applied to generated paths");
        float[] big=Ink.bounds(NotebookDrawing.place(input,350,1000,1050,"large"));
        float[] small=Ink.bounds(NotebookDrawing.place(input,350,1000,1050,"small"));
        check(big[2]-big[0]>n[2]-n[0]&&small[2]-small[0]<n[2]-n[0],"Explicit size changes affect placement");
        float[] limited=Ink.bounds(NotebookDrawing.place(input,990,1000,1050,"large"));
        check(limited[3]<=1050.01f,"Available paper bounds constrain large artwork");
        check(NotebookDrawing.place(Collections.emptyList(),0,1000,1000,"normal").isEmpty(),"No phantom drawing");
        check(NotebookDrawing.place(input,1000,1000,900,"normal").isEmpty(),"No drawing placed outside paper");
        check(!source.pencil&&source.points.get(0)[0]==100,"Placement leaves traced source untouched");
        String first=brush(normal.get(0)),second=brush(normal.get(0));
        check(first.equals(second),"Pencil texture is deterministic for restore and redraw");
        check(!NotebookDrawing.apiError("Drawing API",403,"{\"error\":{\"message\":\"denied sk-testsecret123\"}}")
                .contains("sk-testsecret123"),"API errors redact credentials");
        System.out.println("Notebook drawing checks passed: "+checks);
    }
    private static String brush(Ink.Stroke stroke) {
        StringBuilder result=new StringBuilder();
        PencilBrush.draw(stroke,(ax,ay,bx,by,width,alpha)->result.append(ax).append(ay).append(bx).append(by).append(width).append(alpha));
        return result.toString();
    }
}
