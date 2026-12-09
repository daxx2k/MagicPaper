package com.davide.inkcompanion;

import java.util.*;
import org.json.*;

/** Reuses the numeric grammar and chart renderer; no generated chart pixels. */
public final class NotebookMath {
    private NotebookMath(){}

    public static String calculate(JSONObject formula)throws JSONException {
        String expression=formula.getString("expression");
        if(expression.toLowerCase(Locale.ROOT).matches("(?s).*\\bx\\b.*")&&!formula.has("x"))throw new JSONException("Specify a value for x or request a function graph.");
        double x=formula.optDouble("x",0);
        double value=new Formula(expression).value(x);
        if(!Double.isFinite(value)||!Double.isFinite(x))throw new JSONException("The formula has no finite result.");
        return plain(expression)+" = "+java.math.BigDecimal.valueOf(value).round(java.math.MathContext.DECIMAL64).stripTrailingZeros().toString();
    }

    public static String completeArithmetic(String transcription) {
        String line=plain(transcription).trim();
        if(!line.endsWith("=")||line.length()>160)return "";
        String expression=line.substring(0,line.length()-1).trim();
        if(!expression.matches("[0-9+*/^()., -]+")||!expression.matches(".*[0-9].*"))return "";
        try{
            String equation=calculate(new JSONObject().put("expression",expression.replace(',','.')));
            return equation.substring(equation.lastIndexOf('=')+1).trim();
        }catch(JSONException|IllegalArgumentException error){
            return "";
        }
    }

    public static List<Ink.Stroke> render(JSONObject chart)throws Exception {
        if(!chart.optString("kind","").equals("chart"))throw new JSONException("Unsupported numeric visual.");
        PenScene scene=Visuals.chart(chart);
        ArrayList<Ink.Stroke> result=new ArrayList<>(scene.ink);
        for(PenScene.Label label:scene.labels){
            List<Ink.Stroke> lettering=NotebookLettering.layout(plain(label.text),label.width+80,1200,0,3,label.size);
            if(lettering==null)throw new JSONException("A chart label could not be written. Use shorter labels.");
            for(Ink.Stroke source:lettering){
                Ink.Stroke stroke=Ink.transform(source,label.x-40,label.y,1);stroke.width=source.width;result.add(stroke);
            }
        }
        return result;
    }

    public static String plain(String text){
        return text.replace("\u03c0","pi").replace("\u2212","-").replace("\u00d7","*").replace("\u00f7","/")
                .replace("\u00b2","^2").replace("\u00b3","^3").replace("\u221a","sqrt");
    }

    public static List<Ink.Stroke> place(List<Ink.Stroke> input,float top,float width,float bottom,String size){
        if(input.isEmpty()||bottom<=top)return Collections.emptyList();
        float[] box=Ink.bounds(input);float w=Math.max(1,box[2]-box[0]),h=Math.max(1,box[3]-box[1]);
        float targetWidth=size.equals("small")?600:size.equals("large")?900:820;
        float targetHeight=size.equals("small")?330:size.equals("large")?540:460;
        float factor=Math.min(1,Math.min(Math.min(targetWidth,width-48)/w,Math.min(targetHeight,bottom-top)/h));
        ArrayList<Ink.Stroke> result=new ArrayList<>();
        float left=(width-w*factor)/2;
        for(Ink.Stroke source:input){
            Ink.Stroke stroke=Ink.transform(source,left-box[0]*factor,top-box[1]*factor,factor);
            stroke.width=source.width;stroke.pencil=false;result.add(stroke);
        }
        return result;
    }
}
