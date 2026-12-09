package com.davide.inkcompanion;
import org.json.*;
import java.util.*;
final class ResponseValidator {
    static JSONObject validate(JSONObject result)throws JSONException{
        if(result.optJSONObject("game")!=null)return result;
        if(result.optString("intent","").equals("annotation")){result.put("text","");result.remove("image_prompt");result.put("visuals",new JSONArray());return result;}
        String request=result.optString("recognized_user_text","");
        if(request.trim().isEmpty()&&!result.optBoolean("needs_clarification",false)&&!result.optString("text","").trim().isEmpty())throw new JSONException("Missing faithful request transcription; read the user handwriting again");
        boolean visualRequest=DrawingIntent.wantsVisual(request,result.optString("intent",""))||DrawingIntent.promise(result.optString("text",""));
        JSONArray visuals=result.optJSONArray("visuals");
        if(visuals==null&&result.optJSONObject("drawing")!=null){JSONObject legacy=result.getJSONObject("drawing");if(legacy.optJSONArray("paths")!=null){visuals=new JSONArray().put(new JSONObject().put("kind","diagram").put("paths",legacy.getJSONArray("paths")));result.put("visuals",visuals);}}
        if(result.optBoolean("needs_clarification",false)&&!result.optString("text","").trim().isEmpty()&&!DrawingIntent.promise(result.optString("text",""))&&(visuals==null||visuals.length()==0))return result;
        if(visualRequest&&(visuals==null||visuals.length()==0)){
            String subject=DrawingIntent.basicSubject(request);
            if(!subject.isEmpty()){visuals=new JSONArray().put(new JSONObject().put("kind","sketch").put("subject",subject));result.put("visuals",visuals);}
            else throw new JSONException("Requested drawing is missing from visuals");
        }
        if(visuals!=null){if(visuals.length()>3)throw new JSONException("Too many visuals");for(int i=0;i<visuals.length();i++){try{JSONObject visual=visuals.getJSONObject(i);visual.put("_large_requested",DrawingIntent.wantsLarge(request));visual.put("_small_requested",DrawingIntent.wantsSmall(request));boolean labels=DrawingIntent.wantsLabels(request);visual.put("_caption_requested",labels);if(!labels)visual.remove("caption");
            if(visualRequest&&!labels&&!DrawingIntent.wantsDiagram(request)&&visual.optString("kind","sketch").equals("diagram")){JSONArray shapes=visual.optJSONArray("shapes");if(shapes!=null){JSONArray clean=new JSONArray();for(int j=0;j<shapes.length();j++){JSONObject shape=shapes.getJSONObject(j);if(!shape.optString("type","").equals("label"))clean.put(shape);}visual.put("shapes",clean);}}
            drawableOrFallback(visual,request,visuals.length()==1);}catch(JSONException e){throw e;}catch(Exception e){throw new JSONException("Invalid visual data: "+e.getMessage());}}
            if(visuals.length()>0&&!DrawingIntent.wantsExplanation(request))result.put("text","");
        }
        return result;
    }
    static PenScene drawable(JSONObject visual)throws Exception{PenScene scene=Visuals.read(visual);for(Ink.Stroke stroke:scene.ink){float[] b=Ink.bounds(Collections.singletonList(stroke));if(stroke.points.size()>1&&(b[2]-b[0]>.5f||b[3]-b[1]>.5f))return scene;}throw new JSONException("Visual has no drawable geometry");}
    static PenScene drawableOrFallback(JSONObject visual,String request,boolean single)throws Exception{try{return drawable(visual);}catch(Exception invalid){String subject=single&&!visual.optString("kind","").equals("generated")?DrawingIntent.basicSubject(request):"";if(subject.isEmpty())throw invalid;visual.put("kind","sketch").put("subject",subject);visual.remove("shapes");visual.remove("paths");return drawable(visual);}}
}
