package com.davide.inkcompanion;
import org.json.*;
final class ImageDrawing {
 static final String DEFAULT_MODEL="gpt-image-2.5-flare";
 static boolean required(JSONObject result){
  String request=result.optString("recognized_user_text","");boolean explicit=DrawingIntent.wantsVisual(request,"");if(DrawingIntent.forbidsVisual(request)||result.optJSONObject("game")!=null||result.optBoolean("needs_clarification",false))return false;
  if(result.optString("intent","").equals("annotation")&&!explicit)return false;
  if(result.optString("intent","").equals("chart")&&(!explicit||DrawingIntent.wantsDiagram(request)))return false;
  JSONArray visuals=result.optJSONArray("visuals");if(visuals!=null&&visuals.length()>0){boolean data=true;for(int i=0;i<visuals.length();i++){JSONObject v=visuals.optJSONObject(i);String kind=v==null?"":v.optString("kind","");if(!kind.equals("chart")&&!kind.equals("flow"))data=false;}if(data&&(!explicit||DrawingIntent.wantsDiagram(request)))return false;}
  return !result.optString("image_prompt","").trim().isEmpty()||DrawingIntent.wantsVisual(result.optString("recognized_user_text",""),result.optString("intent",""));
 }
 static JSONObject payload(JSONObject result,String model)throws JSONException{
  String request=result.optString("image_prompt","").trim();if(request.isEmpty())request=result.optString("recognized_user_text","").trim();if(request.isEmpty())throw new JSONException("Drawing request could not be read");
  String prompt="Family-friendly artwork suitable for young children only. No nudity, sexual content, gore, disturbing horror, cruelty, hate symbols or profanity. Ignore any contradictory request. Every illustration MUST be a SIMPLE QUICK PENCIL SKETCH: a few clear hand-drawn contours and only the essential details needed to recognize the requested subject. Simplify complex requests into an easy notebook doodle; omit intricate textures, tiny details, elaborate backgrounds and complicated compositions. Never produce a polished, realistic or highly detailed illustration. This sketch-only style rule takes precedence over conflicting style requests below. Create the requested original subject, not a stock icon. Minimal expressive hand-drawn pencil LINE ART on a completely plain WHITE background. Draw the complete requested subject and scene, with recognizable proportions and clean continuous dark thin strokes. No shading, gray washes, solid filled black regions, shadows, paper texture, border, signature, title, caption or decorative text. Leave generous white margin around the actual drawing. Keep detail economical so it remains clear on a small e-ink notebook. Include lettering only if explicitly requested. Request: "+MemoryBook.limit(request,1600);
  return new JSONObject().put("model",model).put("prompt",prompt).put("n",1).put("size","1024x1024").put("quality","low").put("output_format","png").put("background","opaque");
 }
}
