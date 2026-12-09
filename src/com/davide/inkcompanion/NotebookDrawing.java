package com.davide.inkcompanion;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/** Drawing planning, tracing and placement shared by the incremental notebook. */
public final class NotebookDrawing {
    public static final String DEFAULT_MODEL=ImageDrawing.DEFAULT_MODEL;

    public static final class Plan {
        public final String user,text,prompt,size;
        public final JSONObject math;
        private final JSONObject request;

        private Plan(String user,String text,String prompt,String size,JSONObject request,JSONObject math) {
            this.user=user;this.text=text;this.prompt=prompt;this.size=size;this.request=request;this.math=math;
        }

        public boolean draws() { return !prompt.isEmpty(); }

        public String memoryReply() {
            return math!=null?text+"\n[Numeric chart: "+math.toString()+"]":draws() ? (text.isEmpty()?"":text+"\n")+"[Illustration: "+prompt+"]" : text;
        }
    }

    public static Plan plan(JSONObject answer) throws JSONException {
        String user=answer.getString("user").trim();
        String text=answer.getString("reply").trim();
        JSONObject math=answer.optBoolean("needs_clarification",false)?null:answer.optJSONObject("math");
        boolean numeric=math!=null;
        if(numeric){
            String kind=math.optString("kind","");
            if(kind.equals("formula")){text=NotebookMath.calculate(math);math=null;}
            else if(kind.equals("equation")){text=NotebookMath.plain(math.getString("text"));math=null;}
            else if(!kind.equals("chart"))throw new JSONException("Unsupported math request.");
        }
        JSONObject request=new JSONObject()
                .put("recognized_user_text",user)
                .put("image_prompt",MemoryBook.limit(answer.optString("image_prompt","").trim(),1600))
                .put("needs_clarification",answer.optBoolean("needs_clarification",false));
        String prompt="";
        if(!numeric&&ImageDrawing.required(request)) {
            prompt=request.getString("image_prompt");
            if(prompt.isEmpty())prompt=MemoryBook.limit(user,1600);
            request.put("image_prompt",prompt);
            if(!answer.optBoolean("include_explanation",false))text="";
        }
        String size=answer.optString("drawing_size","normal");
        if(!size.equals("large")&&!size.equals("small"))size="normal";
        if(DrawingIntent.wantsSmall(user))size="small";
        else if(DrawingIntent.wantsLarge(user))size="large";
        return new Plan(user,text,prompt,size,request,math);
    }

    public static JSONObject payload(Plan plan,String model) throws JSONException {
        return ImageDrawing.payload(plan.request,model);
    }

    public static List<Ink.Stroke> trace(int[] pixels,int width,int height) {
        return RasterInk.trace(pixels,width,height).ink;
    }
    public static boolean annotationInside(Ink.Stroke input,float[] box){return DrawingAnnotations.inside(input,box);}


    /** Fits the actual ink, rather than the image's white margins, below the text. */
    public static List<Ink.Stroke> place(List<Ink.Stroke> input,float top,float pageWidth,
                                       float pageBottom,String size) {
        if(input.isEmpty()||pageBottom-top<1||pageWidth<=48)return Collections.emptyList();
        float[] box=Ink.bounds(input);
        float width=Math.max(1,box[2]-box[0]),height=Math.max(1,box[3]-box[1]);
        float factor=DrawingSize.scale(width,height,false,size.equals("large"),size.equals("small"));
        factor=Math.min(factor,Math.min((pageWidth-48)/width,(pageBottom-top)/height));
        if(!Float.isFinite(factor)||factor<=0)return Collections.emptyList();
        float left=(pageWidth-width*factor)/2;
        ArrayList<Ink.Stroke> result=new ArrayList<>();
        for(Ink.Stroke source:input) {
            Ink.Stroke stroke=Ink.transform(source,left-box[0]*factor,top-box[1]*factor,factor);
            stroke.width=2.6f;stroke.pencil=true;
            result.add(stroke);
        }
        return result;
    }

    public static void drawStroke(Canvas canvas,Ink.Stroke stroke,Paint paint) {
        paint.setStrokeCap(Paint.Cap.ROUND);
        PencilBrush.draw(stroke,(ax,ay,bx,by,width,alpha)->{
            paint.setStrokeWidth(width);paint.setAlpha(alpha);
            canvas.drawLine(ax,ay,bx,by,paint);
        });
        paint.setAlpha(255);
    }

    public static String apiError(String service,int status,String body) {
        return ApiFailure.describe(service,status,body);
    }
}
