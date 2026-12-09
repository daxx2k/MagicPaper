package com.davide.inkcompanion;
import java.util.*;
import org.json.*;
public class NotebookMathTest {
 static int checks;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static JSONObject formula(String expression)throws Exception{return new JSONObject().put("kind","formula").put("expression",expression);}
 public static void main(String[] args)throws Exception{
  check(NotebookMath.calculate(formula("2*(3+4)")).endsWith("= 14"),"Local arithmetic precedence");
  check(NotebookMath.calculate(formula("2^3^2")).endsWith("= 512"),"Exponent associativity");
  check(NotebookMath.calculate(formula("-2^2")).endsWith("= -4"),"Unary minus precedence");
  check(NotebookMath.calculate(formula("sin(\u03c0/2)")).endsWith("= 1"),"Unicode pi is normalized");
  check(NotebookMath.calculate(formula("x^2").put("x",3)).endsWith("= 9"),"Specified variable value");
  check(NotebookMath.calculate(formula("1/3")).contains("0.3333333333333333"),"Calculator does not round every result to three decimals");
  check(NotebookMath.calculate(formula("0.1+0.2")).endsWith("= 0.3"),"Floating point display noise is removed");
  for(String bad:new String[]{"1/0","sqrt(-1)","x^2","X^2","system(1)"}){
   boolean rejected=false;try{NotebookMath.calculate(formula(bad));}catch(Exception expected){rejected=true;}
   check(rejected,"Invalid or incomplete expression rejected: "+bad);
  }
  JSONObject plot=new JSONObject().put("kind","chart").put("type","line").put("function","x^2").put("xmin",-2).put("xmax",2).put("xlabel","x").put("ylabel","y");
  NotebookDrawing.Plan plan=NotebookDrawing.plan(new JSONObject().put("user","disegna y=x^2").put("reply","").put("image_prompt","a parabola").put("math",plot));
  check(!plan.draws()&&plan.math!=null,"Exact function graph bypasses the image model");
  List<Ink.Stroke> paths=NotebookMath.render(plot);
  check(paths.stream().anyMatch(path->path.points.size()==241),"Function sampled locally into a real curve");
  for(Ink.Stroke path:paths)for(float[] point:path.points)check(Float.isFinite(point[0])&&Float.isFinite(point[1]),"Finite numeric geometry");
  float[] bounds=Ink.bounds(NotebookMath.place(paths,400,1000,1100,"normal"));
  check(bounds[1]>=399.99f&&bounds[3]<=1100.01f&&bounds[2]-bounds[0]<=820.01f,"Readable chart placement fits page bounds");
  JSONObject bars=new JSONObject("{\"kind\":\"chart\",\"type\":\"bar\",\"categories\":[\"A\",\"B\",\"C\"],\"series\":[{\"values\":[12,28,19]}]}");
  check(!NotebookMath.render(bars).isEmpty(),"Actual numeric series and labels render");
  boolean rejected=false;try{NotebookMath.render(new JSONObject("{\"kind\":\"chart\",\"categories\":[\"A\"],\"series\":[{\"values\":[1,2]}]}"));}catch(Exception expected){rejected=true;}
  check(rejected,"Mismatched categories cannot silently change data");
  NotebookDrawing.Plan scalar=NotebookDrawing.plan(new JSONObject().put("user","2+2").put("reply","5").put("math",formula("2+2")));
  check(scalar.text.endsWith("= 4"),"Computed result overrides an incorrect model answer");
  NotebookDrawing.Plan unclear=NotebookDrawing.plan(new JSONObject().put("user","plot it").put("reply","Which data?").put("needs_clarification",true).put("math",new JSONObject().put("kind","chart")));
  check(unclear.math==null&&!unclear.draws()&&unclear.text.equals("Which data?"),"Missing-data clarification never attempts an invented chart");
  System.out.println("Notebook math checks passed: "+checks);
 }
}
